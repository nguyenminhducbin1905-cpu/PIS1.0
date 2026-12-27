import { Link } from "react-router"

import { Button } from "@/components/ui/button"
import { DoneCircle } from "@/components/ui/done-circle"
import type { Task, TaskCommand } from "@/features/task/task-api"
import { BlockedBadge, PriorityBadge } from "@/features/task/task-badges"
import { ReschedulePanel } from "@/features/task/reschedule-panel"
import { TaskRow } from "@/features/task/task-row"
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
  /** before: viec truoc khi doi, de moi Hoan tac. onSuccess: chi chay khi may chu da nhan. */
  onCommand: (
    command: TaskCommand,
    before: Task,
    onSuccess?: () => void
  ) => void
  onToggleReschedule: (taskId: number) => void
}

/** Han ke thua thi khong doi o subtask (T9): lam vay se am tham gan han rieng cho no. Chi duong toi task cha. */
export function ParentDueNote({ item }: { item: TodayTask }) {
  const { projectId } = item.task
  return (
    <p className="text-xs">
      Hạn theo task cha "{item.parentTitle}": đổi hạn ở task cha trong{" "}
      <Link
        to={
          projectId === undefined
            ? "/tasks?project=inbox"
            : `/tasks?project=${projectId}`
        }
        className="font-medium underline underline-offset-2"
      >
        trang Task
      </Link>
      .
    </p>
  )
}

/**
 * Mot task tren trang Hom nay va tren Lich (SRS T9, T11): ten, task cha, han hieu luc, uu tien, nhan bi chan, o tron
 * Xong. Nut Doi han chi o muc Qua han cua trang Hom nay va chi khi han la cua chinh task.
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

  return (
    <TaskRow
      lead={
        <DoneCircle
          title={task.title}
          disabled={actions.busy}
          onDone={() =>
            actions.onCommand(
              { type: "status", id: task.id, status: "DONE" },
              task
            )
          }
        />
      }
      title={task.title}
      meta={
        <>
          {item.parentTitle && <span>thuộc "{item.parentTitle}"</span>}
          {task.status === "IN_PROGRESS" && (
            <span>Đang làm {task.progress}%</span>
          )}
        </>
      }
      badges={
        <>
          <BlockedBadge task={task} />
          <PriorityBadge priority={task.priority} />
        </>
      }
      due={due}
      overdue={item.overdue}
      actions={
        allowReschedule &&
        item.dueSource === "OWN" && (
          <Button
            size="sm"
            variant="ghost"
            disabled={actions.busy}
            onClick={() => actions.onToggleReschedule(task.id)}
          >
            Đổi hạn
          </Button>
        )
      }
    >
      {allowReschedule && item.dueSource === "PARENT" && (
        <div className="pb-1 pl-9 text-muted-foreground pointer-coarse:pl-12">
          <ParentDueNote item={item} />
        </div>
      )}
      {actions.reschedulingId === task.id && (
        <div className="py-2 pl-9 pointer-coarse:pl-12">
          <ReschedulePanel
            taskId={task.id}
            currentDueAt={task.dueAt}
            pending={actions.busy}
            error={actions.rescheduleError}
            onSubmit={(value) =>
              actions.onCommand(
                { type: "reschedule", id: task.id, ...value },
                task
              )
            }
            onClose={() => actions.onToggleReschedule(task.id)}
          />
        </div>
      )}
    </TaskRow>
  )
}
