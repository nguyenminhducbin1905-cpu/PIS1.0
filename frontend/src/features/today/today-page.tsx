import { useState, type ReactNode } from "react"
import { Link } from "react-router"

import { Button, buttonVariants } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Menu } from "@/components/ui/menu"
import { Pill } from "@/components/ui/pill"
import { StatTile } from "@/components/ui/stat-tile"
import { PriorityBadge } from "@/features/task/task-badges"
import { useAgenda } from "@/features/event/event-api"
import { weekdayShort } from "@/features/event/month-labels"
import { useProjects, type Project } from "@/features/project/project-api"
import { useTaskCommand } from "@/features/task/task-api"
import { TASK_STATUS_LABELS } from "@/features/task/task-labels"
import { WorkProgress } from "@/features/work/work-progress"
import { describeApiError } from "@/lib/api/errors"
import { dayHeading, timeRangeLabel, weekdayLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"
import {
  useToday,
  type Today,
  type TodayEvent,
  type TodayTask,
} from "./today-api"
import { TodayTaskRow, type TaskActions } from "./today-task-row"
import { dueLabel, firstRows, nextUp, TASK_COMMAND_ERRORS } from "./today-view"
import {
  countdownLabel,
  upcomingEvents,
  weekLoad,
  type DayLoad,
  type UpcomingEvent,
} from "./week-view"

/** Mot su kien hom nay (T6): gio, ten, va task gan voi no (co nut) hoac chi ten task gan. */
function TodayEventRow({
  row,
  actions,
}: {
  row: TodayEvent
  actions: TaskActions
}) {
  const { item } = row
  const timing = timeRangeLabel({
    allDay: item.event.allDay,
    startTime: item.startTime,
    endTime: item.endTime,
    continuesFromPreviousDay: item.continuesFromPreviousDay,
    continuesToNextDay: item.continuesToNextDay,
  })

  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-col gap-0.5">
        <span
          className={cn(
            "text-xs tabular-nums",
            item.event.allDay ? "font-medium" : "text-muted-foreground"
          )}
        >
          {timing}
        </span>
        <span className="font-medium">{item.event.title}</span>
        {item.event.location && (
          <span className="text-xs text-muted-foreground">
            {item.event.location}
          </span>
        )}
        {row.linkedTaskTitle && (
          <span className="text-xs text-muted-foreground">
            Task: "{row.linkedTaskTitle}"
            {row.linkedTaskStatus
              ? ` (${TASK_STATUS_LABELS[row.linkedTaskStatus]})`
              : ""}
          </span>
        )}
      </div>
      {row.task && (
        <div className="border-l-2 border-brand-300 pl-3">
          <TodayTaskRow item={row.task} actions={actions} />
        </div>
      )}
    </div>
  )
}

function CardTitle({
  title,
  count,
  tone = "neutral",
}: {
  title: string
  count?: number
  tone?: "neutral" | "danger"
}) {
  return (
    <h2 className="flex items-center gap-2 text-sm font-semibold">
      {title}
      {count !== undefined && (
        <Pill tone={tone === "danger" && count > 0 ? "danger" : "neutral"}>
          {count}
        </Pill>
      )}
    </h2>
  )
}

function Empty({ children }: { children: ReactNode }) {
  return <p className="text-sm text-muted-foreground">{children}</p>
}

function TaskList({
  items,
  actions,
  allowReschedule,
}: {
  items: TodayTask[]
  actions: TaskActions
  allowReschedule?: boolean
}) {
  return (
    <ul className="flex flex-col divide-y">
      {items.map((item) => (
        <li key={item.task.id} className="py-3 first:pt-0 last:pb-0">
          <TodayTaskRow
            item={item}
            actions={actions}
            allowReschedule={allowReschedule}
          />
        </li>
      ))}
    </ul>
  )
}

/** Nhom con trong the "Việc cần làm": tieu de nho va danh sach. */
function Group({
  title,
  count,
  tone,
  children,
}: {
  title: string
  count?: number
  tone?: "neutral" | "danger"
  children: ReactNode
}) {
  return (
    <section className="flex flex-col gap-3">
      <CardTitle title={title} count={count} tone={tone} />
      {children}
    </section>
  )
}

/** Viec tiep theo theo thu tu may chu da xep (T9), kem nut Xong dung chung thao tac voi danh sach. */
function NextUpCard({
  item,
  actions,
  className,
}: {
  item: TodayTask | null
  actions: TaskActions
  className?: string
}) {
  if (item === null) {
    return (
      <Card className={cn("flex flex-col gap-3", className)}>
        <CardTitle title="Việc tiếp theo" />
        <Empty>Không có việc nào có hạn.</Empty>
      </Card>
    )
  }
  const { task } = item
  const due = dueLabel(item, actions.today)
  return (
    <Card className={cn("flex flex-col gap-3", className)}>
      <CardTitle title="Việc tiếp theo" />
      <p className="text-xl leading-snug font-semibold">{task.title}</p>
      <div className="flex flex-wrap items-center gap-1.5">
        {due && (
          <Pill tone={item.overdue ? "danger" : "warning"}>
            {due}
            {item.overdue ? " (quá hạn)" : ""}
          </Pill>
        )}
        <PriorityBadge priority={task.priority} />
        {task.status === "IN_PROGRESS" && (
          <Pill tone="brand">Đang làm {task.progress}%</Pill>
        )}
        {task.blocked && (
          <Pill tone="danger">
            Đang bị chặn bởi "{task.blockedByTitle ?? "?"}"
          </Pill>
        )}
        {item.parentTitle && <Pill>thuộc "{item.parentTitle}"</Pill>}
      </div>
      <Button
        className="mt-auto self-start"
        disabled={actions.busy}
        onClick={() =>
          actions.onCommand({ type: "status", id: task.id, status: "DONE" })
        }
      >
        Xong
      </Button>
    </Card>
  )
}

/** Toi da bao nhieu Goal va bao nhieu Project hien o the tien do (moi loai rieng, de Goal nhieu khong che mat Project). */
const PROGRESS_LIMIT = 3

type ProgressRow = {
  key: string
  name: string
  progress?: number | null
  to: string
}

/** Mot nhom trong the tien do: ten nhom, toi da PROGRESS_LIMIT dong, link "Xem tất cả" khi con nhieu hon. */
function ProgressGroup({
  title,
  rows,
  allTo,
}: {
  title: string
  rows: ProgressRow[]
  allTo: string
}) {
  if (rows.length === 0) {
    return null
  }
  return (
    <section className="flex flex-col gap-2">
      <h3 className="text-xs font-medium text-muted-foreground">
        {title} ({rows.length})
      </h3>
      <ul className="flex flex-col gap-3">
        {rows.slice(0, PROGRESS_LIMIT).map((row) => (
          <li key={row.key} className="flex flex-col gap-1">
            <Link
              to={row.to}
              className="truncate text-sm font-medium hover:underline"
            >
              {row.name}
            </Link>
            <WorkProgress value={row.progress ?? undefined} />
          </li>
        ))}
      </ul>
      {rows.length > PROGRESS_LIMIT && (
        <Link
          to={allTo}
          className="text-sm font-medium text-brand-700 hover:underline"
        >
          Xem tất cả {title} ({rows.length})
        </Link>
      )}
    </section>
  )
}

/**
 * Tien do Goal (tu /api/today) va Project dang chay (tu /api/projects), so lieu may chu da tinh. Bam ten thi mo danh
 * sach da loc (Project cua Goal, Task cua Project).
 */
function ProgressCard({
  goals,
  projects,
  className,
}: {
  goals: Today["activeGoals"]
  projects: Project[]
  className?: string
}) {
  return (
    <Card className={cn("flex flex-col gap-4", className)}>
      <CardTitle title="Tiến độ Goal và Project" />
      {goals.length === 0 && projects.length === 0 ? (
        <Empty>Chưa có Goal hay Project nào đang chạy.</Empty>
      ) : (
        <>
          <ProgressGroup
            title="Goal"
            allTo="/goals"
            rows={goals.map((goal) => ({
              key: `g${goal.id}`,
              name: goal.name,
              progress: goal.progress,
              to: `/projects?goal=${goal.id}`,
            }))}
          />
          <ProgressGroup
            title="Project"
            allTo="/projects"
            rows={projects.map((project) => ({
              key: `p${project.id}`,
              name: project.name,
              progress: project.progress,
              to: `/tasks?project=${project.id}`,
            }))}
          />
        </>
      )}
    </Card>
  )
}

/** So viec co han tung ngay, tu hom nay den 7 ngay sau (dem tu danh sach may chu tra; khong tinh viec qua han). */
function WeekLoadCard({
  load,
  className,
}: {
  load: DayLoad[]
  className?: string
}) {
  const max = Math.max(1, ...load.map((day) => day.count))
  return (
    <Card className={cn("flex flex-col gap-3", className)}>
      <CardTitle title="Việc có hạn trong tuần" />
      <ol
        className="flex h-36 items-end gap-2"
        aria-label="Số việc có hạn theo ngày"
      >
        {load.map((day) => (
          <li
            key={day.date}
            className="flex h-full min-w-0 flex-1 flex-col items-center justify-end gap-1"
            aria-label={`${dayHeading(day.date)}: ${day.count} việc`}
          >
            <span className="text-xs font-semibold tabular-nums">
              {day.count}
            </span>
            <span
              className={cn(
                "w-full max-w-7 rounded-t-md",
                day.isToday ? "bg-brand-950" : "bg-brand-700",
                day.count === 0 && "opacity-25"
              )}
              style={{
                height:
                  day.count === 0
                    ? "3%"
                    : `${Math.round((day.count / max) * 100)}%`,
              }}
            />
            <span
              className={cn(
                "text-xs",
                day.isToday
                  ? "font-semibold text-foreground"
                  : "text-muted-foreground"
              )}
            >
              {day.isToday ? "Nay" : weekdayShort(day.date)}
            </span>
          </li>
        ))}
      </ol>
    </Card>
  )
}

/** The den: su kien co gio sap dien ra gan nhat, dem nguoc theo gio may chu, va hai su kien ke tiep. */
function UpcomingCard({
  events,
  today,
}: {
  events: UpcomingEvent[]
  today: string
}) {
  const [next, ...rest] = events
  return (
    <Card tone="strong" className="flex flex-col gap-3">
      <span className="text-xs font-medium text-neutral-400">Sắp diễn ra</span>
      {next === undefined ? (
        <p className="text-sm text-neutral-300">
          Không có sự kiện có giờ nào sắp tới trong tuần.
        </p>
      ) : (
        <>
          <p className="text-xl leading-snug font-semibold">{next.title}</p>
          <p className="text-4xl font-semibold tracking-tight text-brand-300">
            {countdownLabel(next.minutesUntil)}
          </p>
          <p className="text-sm text-neutral-300 tabular-nums">
            {next.date === today ? "Hôm nay" : dayHeading(next.date)} ·{" "}
            {next.startTime}
            {next.endTime ? ` – ${next.endTime}` : ""}
          </p>
          {rest.length > 0 && (
            <ul className="flex flex-col gap-1.5 border-t border-white/15 pt-3 text-sm">
              {rest.slice(0, 2).map((event) => (
                <li key={event.key} className="flex justify-between gap-3">
                  <span className="min-w-0 truncate">{event.title}</span>
                  <span className="shrink-0 text-neutral-400 tabular-nums">
                    {event.date === today
                      ? "Hôm nay"
                      : weekdayLabel(event.date)}{" "}
                    · {event.startTime}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      <Link
        to="/calendar"
        className={cn(
          buttonVariants({ size: "sm" }),
          "mt-auto self-start bg-brand-300 text-brand-950 hover:bg-brand-300/85"
        )}
      >
        Mở lịch
      </Link>
    </Card>
  )
}

/** Menu "Tạo mới": chuyen toi trang da co khung them va mo san khung do (?create=1), khong lam form moi. */
const CREATE_LINKS = [
  { to: "/tasks?create=1", label: "Task" },
  { to: "/calendar?create=1", label: "Sự kiện" },
  { to: "/goals?create=1", label: "Goal" },
  { to: "/projects?create=1", label: "Project" },
]

/**
 * Trang Hom nay, trang chu cua PIS (SRS T1 den T9). Moi quyet dinh task nao o muc nao do may chu lam
 * (GET /api/today); trang chi hien va dung lai thao tac task co san (Xong, Doi han).
 */
export function TodayPage() {
  const { data, isPending, isError, error } = useToday()
  // Hai nguon da co san, dung chung bo nho tam voi trang Project va trang Lich (khong goi API moi).
  const { data: projects } = useProjects()
  const { data: agenda } = useAgenda(null)
  const command = useTaskCommand()
  const [reschedulingId, setReschedulingId] = useState<number | null>(null)
  const [showAllOverdue, setShowAllOverdue] = useState(false)

  if (isPending) {
    return <p className="text-sm text-muted-foreground">Đang tải...</p>
  }
  if (isError) {
    return (
      <p role="alert" className="text-sm text-destructive">
        {describeApiError(error)}
      </p>
    )
  }

  const commandError = command.isError
    ? describeApiError(command.error, TASK_COMMAND_ERRORS)
    : null
  const isRescheduleError = command.variables?.type === "reschedule"
  const actions: TaskActions = {
    today: data.today,
    dueStyle: "relative",
    busy: command.isPending,
    reschedulingId,
    rescheduleError: isRescheduleError ? commandError : null,
    onCommand: (next) =>
      command.mutate(next, {
        onSuccess: () => {
          if (next.type === "reschedule") {
            setReschedulingId(null)
          }
        },
      }),
    onToggleReschedule: (taskId) => {
      command.reset()
      setReschedulingId((current) => (current === taskId ? null : taskId))
    },
  }
  const activeProjects = (projects ?? []).filter(
    (project) => project.status === "ACTIVE"
  )
  const overdue = firstRows(data.overdue, showAllOverdue)
  const noDueTasks =
    data.overdue.length === 0 &&
    data.dueToday.length === 0 &&
    data.nextDays.length === 0

  return (
    <div className="flex flex-col gap-4">
      {/* Dai xanh dau trang: ngay, tieu de, Tao moi va bon o so. Moi so la do dai danh sach may chu tra ve. */}
      <section className="flex flex-col gap-6 rounded-3xl bg-linear-to-br from-brand-950 to-brand-700 p-5 text-white sm:p-6">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div className="flex flex-col gap-1">
            <span className="text-sm">{dayHeading(data.today)}</span>
            <h1 className="text-3xl font-semibold tracking-tight">Hôm nay</h1>
          </div>
          <Menu
            label="+ Tạo mới"
            align="end"
            summaryClassName={cn(
              buttonVariants(),
              "bg-brand-300 text-brand-950 hover:bg-brand-300/85 hover:text-brand-950"
            )}
          >
            {CREATE_LINKS.map((link) => (
              <Link
                key={link.to}
                to={link.to}
                className={cn(
                  buttonVariants({ variant: "ghost", size: "sm" }),
                  "justify-start"
                )}
              >
                {link.label}
              </Link>
            ))}
          </Menu>
        </div>
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
          <StatTile
            label="Đến hạn hôm nay"
            value={data.dueToday.length}
            tone="accent"
          />
          <StatTile
            label="Quá hạn"
            value={data.overdue.length}
            tone={data.overdue.length > 0 ? "danger" : "glass"}
          />
          <StatTile
            label="Sự kiện hôm nay"
            value={data.events.length}
            tone="glass"
          />
          <StatTile
            label="Xong trong 7 ngày"
            value={data.doneLast7Days}
            tone="glass"
          />
        </div>
      </section>

      {commandError && !isRescheduleError && (
        <p role="alert" className="text-sm text-destructive">
          {commandError}
        </p>
      )}

      {/* Mot luoi: tren may tinh hang 1 la ba the ngan cao bang nhau, hang 2 la viec can lam (rong) va cot the ben phai.
          Tren dien thoai xep mot cot theo do uu tien (order): viec tiep theo, viec can lam, sap dien ra, su kien hom
          nay, dang lam, roi moi den tien do va viec trong tuan. */}
      <div className="grid gap-4 lg:grid-cols-3">
        <NextUpCard
          item={nextUp(data)}
          actions={actions}
          className="order-1 lg:order-none"
        />
        <ProgressCard
          goals={data.activeGoals}
          projects={activeProjects}
          className="order-4 lg:order-none"
        />
        <WeekLoadCard
          load={weekLoad(data.today, data.dueToday.length, data.nextDays)}
          className="order-5 lg:order-none"
        />
        <div className="order-2 flex flex-col gap-4 lg:order-none lg:col-span-2 lg:self-start">
          <Card className="flex flex-col gap-6">
            {noDueTasks && (
              <div className="flex flex-col gap-3">
                <CardTitle title="Việc cần làm" />
                <Empty>Không có việc quá hạn hay sắp đến hạn.</Empty>
              </div>
            )}

            {data.overdue.length > 0 && (
              <Group title="Quá hạn" count={data.overdue.length} tone="danger">
                <TaskList
                  items={overdue.shown}
                  actions={actions}
                  allowReschedule
                />
                {overdue.hidden > 0 && (
                  <Button
                    size="sm"
                    variant="ghost"
                    className="self-start"
                    onClick={() => setShowAllOverdue(true)}
                  >
                    Hiện thêm {overdue.hidden}
                  </Button>
                )}
              </Group>
            )}

            {data.dueToday.length > 0 && (
              <Group title="Đến hạn hôm nay" count={data.dueToday.length}>
                <TaskList items={data.dueToday} actions={actions} />
              </Group>
            )}

            {data.nextDays.length > 0 && (
              <Group title="7 ngày tới">
                {data.nextDays.map((day) => (
                  <div key={day.date} className="flex flex-col gap-2">
                    <h3 className="text-xs font-medium text-muted-foreground">
                      {dayHeading(day.date)}
                    </h3>
                    <TaskList items={day.tasks} actions={actions} />
                  </div>
                ))}
              </Group>
            )}
          </Card>
        </div>
        <div className="order-3 flex flex-col gap-4 lg:order-none lg:self-start">
          <UpcomingCard
            events={upcomingEvents(agenda?.days ?? [], data.today, data.now)}
            today={data.today}
          />
          <Card className="flex flex-col gap-3">
            <CardTitle title="Sự kiện hôm nay" count={data.events.length} />
            {data.events.length === 0 ? (
              <Empty>Hôm nay không có sự kiện.</Empty>
            ) : (
              <ul className="flex flex-col divide-y">
                {data.events.map((row) => (
                  <li
                    key={`${row.item.event.id}-${row.item.startTime ?? ""}`}
                    className="py-3 first:pt-0 last:pb-0"
                  >
                    <TodayEventRow row={row} actions={actions} />
                  </li>
                ))}
              </ul>
            )}
          </Card>

          <Card className="flex flex-col gap-3">
            <CardTitle title="Đang làm" count={data.inProgress.length} />
            {data.inProgress.length === 0 ? (
              <Empty>Không có việc đang làm.</Empty>
            ) : (
              <TaskList items={data.inProgress} actions={actions} />
            )}
          </Card>
        </div>
      </div>
    </div>
  )
}
