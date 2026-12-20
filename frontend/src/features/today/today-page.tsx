import { useState, type ReactNode } from "react"

import { Button } from "@/components/ui/button"
import { PriorityBadge } from "@/features/task/task-badges"
import { useTaskCommand, type TaskCommand } from "@/features/task/task-api"
import { TASK_STATUS_LABELS } from "@/features/task/task-labels"
import { ReschedulePanel } from "@/features/task/reschedule-panel"
import { WorkProgress } from "@/features/work/work-progress"
import { describeApiError } from "@/lib/api/errors"
import { dayHeading, timeRangeLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"
import { useToday, type TodayEvent, type TodayTask } from "./today-api"
import { dueLabel, firstRows } from "./today-view"

const COMMAND_ERRORS = {
  404: "Task không còn tồn tại.",
  409: "Trạng thái đã thay đổi, trang đã được làm mới.",
}

type TaskActions = {
  today: string
  busy: boolean
  /** Id task dang mo khung Doi han (chi o muc Qua han). */
  reschedulingId: number | null
  rescheduleError: string | null
  onCommand: (command: TaskCommand) => void
  onToggleReschedule: (taskId: number) => void
}

/**
 * Mot task tren trang (SRS T9): ten, task cha, han hieu luc, uu tien, nhan bi chan, nut Xong. Nut Doi han chi o muc
 * Qua han va chi khi han la cua chinh task: han ke thua ma doi o subtask se am tham gan han rieng cho no.
 */
function TodayTaskRow({
  item,
  actions,
  allowReschedule = false,
}: {
  item: TodayTask
  actions: TaskActions
  allowReschedule?: boolean
}) {
  const { task } = item
  const due = dueLabel(item, actions.today)
  const canReschedule = allowReschedule && item.dueSource === "OWN"
  const rescheduling = actions.reschedulingId === task.id

  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center gap-2">
        <div className="flex min-w-0 flex-1 flex-col">
          <span className="font-medium">{task.title}</span>
          <span className="flex flex-wrap gap-x-2 text-xs text-muted-foreground">
            {item.parentTitle && <span>thuộc "{item.parentTitle}"</span>}
            {due && (
              <span
                className={cn(item.overdue && "font-medium text-destructive")}
              >
                {due}
                {item.overdue ? " (quá hạn)" : ""}
              </span>
            )}
            {task.status === "IN_PROGRESS" && (
              <span>Đang làm {task.progress}%</span>
            )}
          </span>
        </div>
        <PriorityBadge priority={task.priority} />
        {task.blocked && (
          <span className="rounded-full bg-destructive/10 px-2 py-0.5 text-xs font-medium text-destructive">
            Đang bị chặn bởi "{task.blockedByTitle ?? "?"}"
          </span>
        )}
        <div className="flex items-center gap-1">
          <Button
            size="sm"
            disabled={actions.busy}
            onClick={() =>
              actions.onCommand({ type: "status", id: task.id, status: "DONE" })
            }
          >
            Xong
          </Button>
          {canReschedule && (
            <Button
              size="sm"
              variant="outline"
              disabled={actions.busy}
              onClick={() => actions.onToggleReschedule(task.id)}
            >
              Dời hạn
            </Button>
          )}
        </div>
      </div>
      {allowReschedule && item.dueSource === "PARENT" && (
        <p className="text-xs text-muted-foreground">
          Hạn theo task cha "{item.parentTitle}": dời hạn ở task cha trong trang
          Task.
        </p>
      )}
      {rescheduling && (
        <ReschedulePanel
          taskId={task.id}
          currentDueAt={task.dueAt}
          pending={actions.busy}
          error={actions.rescheduleError}
          onSubmit={(value) =>
            actions.onCommand({ type: "reschedule", id: task.id, ...value })
          }
          onClose={() => actions.onToggleReschedule(task.id)}
        />
      )}
    </div>
  )
}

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
      <div className="flex flex-wrap items-start gap-3">
        <span
          className={cn(
            "w-32 shrink-0 text-sm tabular-nums",
            item.event.allDay ? "font-medium" : "text-muted-foreground"
          )}
        >
          {timing}
        </span>
        <div className="flex min-w-0 flex-1 flex-col">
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
      </div>
      {row.task && (
        <div className="ml-4 border-l pl-3 sm:ml-35">
          <TodayTaskRow item={row.task} actions={actions} />
        </div>
      )}
    </div>
  )
}

function Section({
  title,
  count,
  children,
}: {
  title: string
  count?: number
  children: ReactNode
}) {
  return (
    <section className="flex flex-col gap-3">
      <h2 className="text-sm font-medium">
        {title}
        {count !== undefined && (
          <span className="ml-1 text-muted-foreground">({count})</span>
        )}
      </h2>
      {children}
    </section>
  )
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
    <ul className="flex flex-col divide-y rounded-lg border">
      {items.map((item) => (
        <li key={item.task.id} className="p-3">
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
    ? describeApiError(command.error, COMMAND_ERRORS)
    : null
  const isRescheduleError = command.variables?.type === "reschedule"
  const actions: TaskActions = {
    today: data.today,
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
  const nothing =
    data.events.length === 0 &&
    data.overdue.length === 0 &&
    data.dueToday.length === 0 &&
    data.nextDays.length === 0 &&
    data.inProgress.length === 0

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h1 className="text-lg font-medium">
          Hôm nay · {dayHeading(data.today)}
        </h1>
        <span className="text-sm text-muted-foreground">
          Xong trong 7 ngày: {data.doneLast7Days}
        </span>
      </div>

      {commandError && !isRescheduleError && (
        <p role="alert" className="text-sm text-destructive">
          {commandError}
        </p>
      )}

      {nothing && (
        <p className="text-sm text-muted-foreground">
          Hôm nay không có sự kiện, việc quá hạn hay việc sắp đến hạn.
        </p>
      )}

      {data.events.length > 0 && (
        <Section title="Sự kiện hôm nay" count={data.events.length}>
          <ul className="flex flex-col divide-y rounded-lg border">
            {data.events.map((row) => (
              <li
                key={`${row.item.event.id}-${row.item.startTime ?? ""}`}
                className="p-3"
              >
                <TodayEventRow row={row} actions={actions} />
              </li>
            ))}
          </ul>
        </Section>
      )}

      {data.overdue.length > 0 && (
        <Section title="Quá hạn" count={data.overdue.length}>
          <TaskList items={overdue.shown} actions={actions} allowReschedule />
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
        </Section>
      )}

      {data.dueToday.length > 0 && (
        <Section title="Đến hạn hôm nay" count={data.dueToday.length}>
          <TaskList items={data.dueToday} actions={actions} />
        </Section>
      )}

      {data.nextDays.length > 0 && (
        <Section title="7 ngày tới">
          {data.nextDays.map((day) => (
            <div key={day.date} className="flex flex-col gap-2">
              <h3 className="text-xs font-medium text-muted-foreground">
                {dayHeading(day.date)}
              </h3>
              <TaskList items={day.tasks} actions={actions} />
            </div>
          ))}
        </Section>
      )}

      {data.inProgress.length > 0 && (
        <Section title="Đang làm" count={data.inProgress.length}>
          <TaskList items={data.inProgress} actions={actions} />
        </Section>
      )}

      {data.activeGoals.length > 0 && (
        <Section title="Goal đang chạy">
          <ul className="flex flex-col gap-3 rounded-lg border p-3">
            {data.activeGoals.map((goal) => (
              <li key={goal.id} className="flex flex-col gap-1">
                <span className="text-sm font-medium">{goal.name}</span>
                <WorkProgress value={goal.progress} />
              </li>
            ))}
          </ul>
        </Section>
      )}
    </div>
  )
}
