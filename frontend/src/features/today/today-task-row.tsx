import { Button } from "@/components/ui/button"
import { PriorityBadge } from "@/features/task/task-badges"
import type { TaskCommand } from "@/features/task/task-api"
import { ReschedulePanel } from "@/features/task/reschedule-panel"
import { cn } from "@/lib/utils"
import type { TodayTask } from "./today-api"
import { dueLabel, dueTimeLabel } from "./today-view"

export type TaskActions = {
  today: string
  busy: boolean
  /** "relative": "Hạn hôm nay 23:59" (trang Hom nay); "time": "Hạn 23:59" (Lich, da nam duoi tieu de ngay). */
  dueStyle: "relative" | "time"
  /** Id task dang mo khung Doi han (chi o muc Qua han). */
  reschedulingId: number | null
  rescheduleError: string | null
  onCommand: (command: TaskCommand) => void
  onToggleReschedule: (taskId: number) => void
}

/**
 * Mot task tren trang Hom nay va tren Lich (SRS T9, T11): ten, task cha, han hieu luc, uu tien, nhan bi chan, nut
 * Xong. Nut Doi han chi o muc Qua han cua trang Hom nay va chi khi han la cua chinh task: han ke thua ma doi o
 * subtask se am tham gan han rieng cho no.
 */
export function TodayTaskRow({
  item,
  actions,
  allowReschedule = false,
}: {
  item: TodayTask
  actions: TaskActions
  allowReschedule?: boolean
}) {
  const { task } = item
  const due =
    actions.dueStyle === "time"
      ? dueTimeLabel(item)
      : dueLabel(item, actions.today)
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
