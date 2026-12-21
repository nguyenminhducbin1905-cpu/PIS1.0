import { useState, type ReactNode } from "react"
import { Link } from "react-router"

import { Button, buttonVariants } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Menu } from "@/components/ui/menu"
import { Pill } from "@/components/ui/pill"
import { StatTile } from "@/components/ui/stat-tile"
import { PriorityBadge } from "@/features/task/task-badges"
import { useTaskCommand } from "@/features/task/task-api"
import { TASK_STATUS_LABELS } from "@/features/task/task-labels"
import { WorkProgress } from "@/features/work/work-progress"
import { describeApiError } from "@/lib/api/errors"
import { dayHeading, timeRangeLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"
import { useToday, type TodayEvent, type TodayTask } from "./today-api"
import { TodayTaskRow, type TaskActions } from "./today-task-row"
import { dueLabel, firstRows, nextUp, TASK_COMMAND_ERRORS } from "./today-view"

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

/** The den noi bat: viec tiep theo theo thu tu may chu da xep (T9), kem nut Xong dung chung thao tac voi danh sach. */
function NextUpCard({
  item,
  actions,
}: {
  item: TodayTask | null
  actions: TaskActions
}) {
  if (item === null) {
    return (
      <Card tone="strong" className="flex flex-col gap-3">
        <span className="text-xs text-neutral-400">Việc tiếp theo</span>
        <p className="text-lg font-medium">Không có việc nào có hạn.</p>
      </Card>
    )
  }
  const { task } = item
  const due = dueLabel(item, actions.today)
  return (
    <Card tone="strong" className="flex flex-col gap-3">
      <span className="text-xs text-neutral-400">Việc tiếp theo</span>
      <p className="text-xl leading-snug font-semibold">{task.title}</p>
      <div className="flex flex-wrap items-center gap-2 text-sm">
        {due && (
          <span
            className={cn(
              item.overdue ? "font-medium text-[#ff8a80]" : "text-neutral-300"
            )}
          >
            {due}
            {item.overdue ? " (quá hạn)" : ""}
          </span>
        )}
        <PriorityBadge priority={task.priority} />
      </div>
      <Button
        size="sm"
        className="mt-auto self-start bg-brand-300 text-brand-950 hover:bg-brand-300/85"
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

/** Menu "Tạo mới": chi chuyen toi trang da co khung them, khong mo form moi. */
const CREATE_LINKS = [
  { to: "/tasks", label: "Task" },
  { to: "/calendar", label: "Sự kiện" },
  { to: "/goals", label: "Goal" },
  { to: "/projects", label: "Project" },
]

/**
 * Trang Hom nay, trang chu cua PIS (SRS T1 den T9). Moi quyet dinh task nao o muc nao do may chu lam
 * (GET /api/today); trang chi hien va dung lai thao tac task co san (Xong, Doi han).
 */
export function TodayPage() {
  const { data, isPending, isError, error } = useToday()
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
  const overdue = firstRows(data.overdue, showAllOverdue)
  const noDueTasks =
    data.overdue.length === 0 &&
    data.dueToday.length === 0 &&
    data.nextDays.length === 0

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div className="flex flex-col gap-1">
          <span className="text-sm text-muted-foreground">
            {dayHeading(data.today)}
          </span>
          <h1 className="text-2xl font-semibold tracking-tight">Hôm nay</h1>
        </div>
        <Menu
          label="+ Tạo mới"
          align="end"
          summaryClassName={cn(
            buttonVariants(),
            "text-primary-foreground hover:text-primary-foreground"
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
        <StatTile label="Đến hạn hôm nay" value={data.dueToday.length} />
        <StatTile label="Quá hạn" value={data.overdue.length} alert />
        <StatTile label="Sự kiện hôm nay" value={data.events.length} />
        <StatTile label="Xong trong 7 ngày" value={data.doneLast7Days} />
      </div>

      {commandError && !isRescheduleError && (
        <p role="alert" className="text-sm text-destructive">
          {commandError}
        </p>
      )}

      {/* Hai cot: viec can lam ben trai (rong), the ngan ben phai. Moi cot tu xep doc nen khong co o trong khi
          the cao thap khac nhau; tren dien thoai thu tu la: viec tiep theo, viec can lam, su kien, Goal, dang lam. */}
      <div className="grid items-start gap-4 lg:grid-cols-3">
        <div className="flex flex-col gap-4 lg:col-span-2">
          <NextUpCard item={nextUp(data)} actions={actions} />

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
        <div className="flex flex-col gap-4">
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
            <CardTitle title="Goal đang chạy" count={data.activeGoals.length} />
            {data.activeGoals.length === 0 ? (
              <Empty>Chưa có Goal nào đang chạy.</Empty>
            ) : (
              <ul className="flex flex-col gap-3">
                {data.activeGoals.map((goal) => (
                  <li key={goal.id} className="flex flex-col gap-1">
                    <span className="text-sm font-medium">{goal.name}</span>
                    <WorkProgress value={goal.progress} />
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
