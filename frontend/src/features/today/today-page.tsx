import { useState } from "react"
import { Link } from "react-router"

import { Button, buttonVariants } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Menu, MenuLink } from "@/components/ui/menu"
import { PageHeader } from "@/components/ui/page-header"
import { Pill } from "@/components/ui/pill"
import { useAgenda } from "@/features/event/event-api"
import { weekdayShort } from "@/features/event/month-labels"
import { useProjects, type Project } from "@/features/project/project-api"
import { SuggestionCard } from "@/features/suggestion/suggestion-card"
import { useTaskCommand } from "@/features/task/task-api"
import { TASK_STATUS_LABELS } from "@/features/task/task-labels"
import { closedBy, offerUndo } from "@/features/task/undo"
import { AllRecordedDone } from "@/features/work/all-recorded-done"
import { WorkProgress } from "@/features/work/work-progress"
import { describeApiError } from "@/lib/api/errors"
import { dayHeading, timeRangeLabel, weekdayLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"
import { OverduePanel } from "./overdue-panel"
import { QuickAdd } from "./quick-add"
import {
  useToday,
  type Today,
  type TodayEvent,
  type TodayTask,
} from "./today-api"
import { TodayTaskRow, type TaskActions } from "./today-task-row"
import { daySummary, planDay, TASK_COMMAND_ERRORS } from "./today-view"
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
    <div className="flex flex-col gap-1">
      <div className="flex flex-col gap-0.5">
        <span
          className={cn(
            "text-xs tabular-nums",
            item.event.allDay ? "font-medium" : "text-muted-foreground"
          )}
        >
          {timing}
        </span>
        <span className="text-[15px] leading-5 font-medium wrap-anywhere">
          {item.event.title}
        </span>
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
      {row.task && <TodayTaskRow item={row.task} actions={actions} />}
    </div>
  )
}

function CardTitle({ title, count }: { title: string; count?: number }) {
  return (
    <h2 className="flex items-center gap-2 text-sm font-semibold">
      {title}
      {count !== undefined && <Pill>{count}</Pill>}
    </h2>
  )
}

/** Mot muc cua danh sach viec: tieu de nho va cac dong. Muc trong thi khong hien. */
function TaskGroup({
  title,
  items,
  actions,
  className,
}: {
  title: string
  items: TodayTask[]
  actions: TaskActions
  className?: string
}) {
  if (items.length === 0) {
    return null
  }
  return (
    <section className={cn("flex flex-col gap-1", className)}>
      <h2 className="px-2 text-sm font-semibold">{title}</h2>
      <ul>
        {items.map((item) => (
          <li key={item.task.id}>
            <TodayTaskRow item={item} actions={actions} />
          </li>
        ))}
      </ul>
    </section>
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
  title: "Goal" | "Project"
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
            <AllRecordedDone
              kind={title}
              status="ACTIVE"
              progress={row.progress}
            />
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
 * Tien do Goal (tu /api/today) va Project dang lam (tu /api/projects), so lieu may chu da tinh. Bam ten thi mo Goal do
 * kem cac Project, hoac danh sach Task cua Project.
 */
function ProgressCard({
  goals,
  projects,
}: {
  goals: Today["activeGoals"]
  projects: Project[]
}) {
  return (
    <Card className="flex flex-col gap-4">
      <CardTitle title="Tiến độ" />
      {goals.length === 0 && projects.length === 0 ? (
        <p className="text-sm text-muted-foreground">
          Chưa có Goal hay Project nào đang làm.
        </p>
      ) : (
        <>
          <ProgressGroup
            title="Goal"
            allTo="/goals"
            rows={goals.map((goal) => ({
              key: `g${goal.id}`,
              name: goal.name,
              progress: goal.progress,
              to: `/goals?goal=${goal.id}`,
            }))}
          />
          <ProgressGroup
            title="Project"
            allTo="/goals"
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
function WeekLoadCard({ load }: { load: DayLoad[] }) {
  const max = Math.max(1, ...load.map((day) => day.count))
  return (
    <Card className="flex flex-col gap-3">
      <CardTitle title="Việc có hạn trong tuần" />
      <ol
        className="flex h-20 items-end gap-1.5"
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
    <Card tone="strong" className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-3 text-xs text-neutral-300">
        <h2 className="font-medium">Sắp diễn ra</h2>
        <Link to="/calendar" className="font-medium text-brand-300">
          Mở lịch
        </Link>
      </div>
      {next === undefined ? (
        <p className="text-sm text-neutral-300">
          Không có sự kiện có giờ nào sắp tới trong tuần.
        </p>
      ) : (
        <>
          <p className="text-lg leading-snug font-semibold wrap-anywhere">
            {next.title}
          </p>
          <p className="text-2xl font-semibold tracking-tight text-brand-300">
            {countdownLabel(next.minutesUntil)}
          </p>
          <p className="text-sm text-neutral-300 tabular-nums">
            {next.date === today ? "Hôm nay" : dayHeading(next.date)},{" "}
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
                    {event.startTime}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </Card>
  )
}

/** Menu "Tạo mới": chuyen toi trang da co khung them va mo san khung do, khong lam form moi. */
const CREATE_LINKS = [
  { to: "/tasks?create=1", label: "Task" },
  { to: "/calendar?create=1", label: "Sự kiện" },
  { to: "/goals?create=goal", label: "Goal" },
  { to: "/goals?create=project", label: "Project" },
]

/**
 * Trang Hom nay, trang chu cua PIS (SRS T1 den T9). Moi quyet dinh task nao o muc nao do may chu lam
 * (GET /api/today); trang chi hien va dung lai thao tac task co san (Xong, Doi han, Huy). Danh sach viec nam tren cung:
 * so lieu thu gon thanh mot dong, viec qua han gom thanh mot dong.
 */
export function TodayPage() {
  const { data, isPending, isError, error } = useToday()
  // Hai nguon da co san, dung chung bo nho tam voi trang Goal va trang Lich (khong goi API moi).
  const { data: projects } = useProjects()
  const { data: agenda } = useAgenda(null)
  const command = useTaskCommand()
  const [reschedulingId, setReschedulingId] = useState<number | null>(null)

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
    onCommand: (next, before, onSuccess) =>
      command.mutate(next, {
        onSuccess: () => {
          offerUndo(closedBy(next, before))
          if (next.type === "reschedule") {
            setReschedulingId(null)
          }
          onSuccess?.()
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
  const plan = planDay(data)

  return (
    <div className="flex flex-col gap-4">
      <PageHeader
        title="Hôm nay"
        sub={`${dayHeading(data.today)}. ${daySummary(data)}`}
      >
        <Menu trigger={<Button variant="outline">Tạo mới</Button>}>
          {CREATE_LINKS.map(({ to, label }) => (
            <MenuLink key={to} render={<Link to={to} />}>
              {label}
            </MenuLink>
          ))}
        </Menu>
      </PageHeader>

      {commandError && !isRescheduleError && (
        <p role="alert" className="text-sm text-destructive">
          {commandError}
        </p>
      )}

      {/* May tinh: danh sach viec ben trai, lich va so lieu ben phai. Dien thoai: mot cot theo thu tu order, su kien hom
          nay dung ngay sau viec hom nay (va khung "PIS định nhắc", neu co). */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-[minmax(0,1fr)_17.5rem] lg:items-start">
        <div className="contents lg:flex lg:flex-col lg:gap-3">
          <div className="order-1 flex flex-col gap-3">
            <QuickAdd />
            <OverduePanel
              items={data.overdue}
              actions={actions}
              now={data.now}
            />
          </div>
          <Card className="order-2 flex flex-col gap-5 p-2 pb-3">
            {plan.focus.length === 0 && (
              <p className="px-2 pt-2 text-sm text-muted-foreground">
                {data.overdue.length > 0
                  ? "Bảy ngày tới không có việc nào có hạn. Xử lý việc quá hạn ở trên trước nhé."
                  : "Không có việc nào sắp đến hạn. Gõ vào ô Thêm nhanh ở trên để thêm."}
              </p>
            )}
            <TaskGroup
              title="Làm trước"
              items={plan.focus}
              actions={actions}
              className="rounded-xl bg-accent/45 py-3"
            />
            <TaskGroup
              title="Còn lại hôm nay"
              items={plan.laterToday}
              actions={actions}
            />
            {plan.nextDays.map((day) => (
              <TaskGroup
                key={day.date}
                title={dayHeading(day.date)}
                items={day.tasks}
                actions={{ ...actions, dueStyle: "time" }}
              />
            ))}
            <TaskGroup
              title="Đang làm, chưa tới hạn"
              items={plan.inProgress}
              actions={actions}
            />
            <Link
              to="/tasks"
              className={cn(
                buttonVariants({ variant: "ghost", size: "sm" }),
                "-ml-1 self-start"
              )}
            >
              Xem mọi việc
            </Link>
          </Card>
          <SuggestionCard className="order-2" />
        </div>

        <div className="contents lg:flex lg:flex-col lg:gap-3">
          <div className="order-3">
            <UpcomingCard
              events={upcomingEvents(agenda?.days ?? [], data.today, data.now)}
              today={data.today}
            />
          </div>
          <Card className="order-3 flex flex-col gap-3">
            <CardTitle title="Sự kiện hôm nay" count={data.events.length} />
            {data.events.length === 0 ? (
              <p className="text-sm text-muted-foreground">
                Hôm nay không có sự kiện.
              </p>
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
          <div className="order-4">
            <WeekLoadCard
              load={weekLoad(data.today, data.dueToday.length, data.nextDays)}
            />
          </div>
          <div className="order-5">
            <ProgressCard goals={data.activeGoals} projects={activeProjects} />
          </div>
        </div>
      </div>
    </div>
  )
}
