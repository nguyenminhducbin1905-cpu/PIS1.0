import type { ReactNode } from "react"

import { ColorDot } from "@/components/ui/color-dot"
import { DoneCircle } from "@/components/ui/done-circle"
import { ExpandButton } from "@/components/ui/expand-button"
import { MenuItem, MenuSeparator, MoreMenu } from "@/components/ui/menu"
import { WorkProgress } from "@/features/work/work-progress"
import { formatDateTime } from "@/lib/format"
import { BlockedBadge, PriorityBadge, TaskStatusBadge } from "./task-badges"
import { taskDue } from "./task-due"
import { isOpenStatus } from "./task-labels"
import { TaskRow } from "./task-row"
import type { Task } from "./task-api"

type TaskItemProps = {
  task: Task
  /** Moc "bay gio" (mili giay) de danh dau qua han; lay mot lan o trang cho on dinh. */
  now: number
  /** Hom nay theo may chu, de ghi "Hạn hôm nay"; chua tai xong thi bo trong. */
  today?: string
  /** Ten Project, chi hien khi xem "Tat ca". */
  projectName?: string
  /** Tag cua task kem mau (cham mau truoc ten). */
  tags: { id: number; name: string; color?: string }[]
  /** Moi subtask cua task nay, ke ca subtask dang bi bo loc an. */
  subtasks: Task[]
  isSubtask: boolean
  /** Dang mo phan chi tiet: mo ta, thanh tien do, cac subtask. */
  open: boolean
  /** Hien cac subtask ca khi phan chi tiet dang gap: loc trung chung, hoac mot subtask dang mo form. */
  showSubtasks: boolean
  onToggle: () => void
  busy: boolean
  /** Luu tien do bang thanh keo; Promise de thanh biet luc gui xong (loi thi tro ve gia tri cu). */
  onProgress: (progress: number) => Promise<unknown>
  onDone: () => void
  onReopen: () => void
  onCancel: () => void
  onEdit: () => void
  onReschedule: () => void
  onAddSubtask: () => void
  onDelete: () => void
  /** Form dang mo cho task nay (sua, doi han, them subtask), hien ca khi phan chi tiet dang gap. */
  panel?: ReactNode
  /** Cac dong subtask, nam trong phan chi tiet. */
  children?: ReactNode
}

/** Chi tiet khong co san tren dong: mo ta, tien do keo duoc, so phut, moc thoi gian. */
function Details({
  task,
  busy,
  onProgress,
}: Pick<TaskItemProps, "task" | "busy" | "onProgress">) {
  const facts = [
    task.estimatedMinutes !== undefined
      ? `Ước tính ${task.estimatedMinutes} phút`
      : null,
    task.actualMinutes !== undefined
      ? `Thực tế ${task.actualMinutes} phút`
      : null,
    task.completedAt ? `Xong lúc ${formatDateTime(task.completedAt)}` : null,
    task.cancelledAt ? `Hủy lúc ${formatDateTime(task.cancelledAt)}` : null,
    task.blockedByTaskId !== undefined && !task.blocked
      ? `Phụ thuộc "${task.blockedByTitle ?? "?"}" (không còn chặn)`
      : null,
  ].filter(Boolean)
  const draggable = isOpenStatus(task.status) && !task.hasEligibleSubtasks

  return (
    <div className="flex flex-col gap-1.5 text-sm">
      {task.description && (
        <p className="break-words whitespace-pre-line">{task.description}</p>
      )}
      <div className="flex max-w-sm items-center gap-3">
        <span className="shrink-0 text-xs text-muted-foreground">Tiến độ</span>
        <div className="min-w-0 flex-1">
          {/* Task la dang mo: thanh keo toi 95, o tron dau dong la duong toi 100% (R3). */}
          <WorkProgress
            value={task.progress}
            busy={busy}
            onCommit={draggable ? onProgress : undefined}
          />
        </div>
      </div>
      {task.hasEligibleSubtasks && (
        <p className="text-xs text-muted-foreground">
          Tiến độ và trạng thái tính theo subtask.
        </p>
      )}
      {facts.length > 0 && (
        <p className="text-xs text-muted-foreground">{facts.join(", ")}</p>
      )}
    </div>
  )
}

/**
 * Mot task tren trang Task: mot dong, bam ten thi mo chi tiet. Danh dau xong bang o tron; task cha tinh theo subtask
 * (R4) nen o do la nut mo subtask. Moi thao tac khac nam trong menu "⋯".
 */
export function TaskItem({
  task,
  now,
  today,
  projectName,
  tags,
  subtasks,
  isSubtask,
  open,
  showSubtasks,
  onToggle,
  busy,
  onProgress,
  onDone,
  onReopen,
  onCancel,
  onEdit,
  onReschedule,
  onAddSubtask,
  onDelete,
  panel,
  children,
}: TaskItemProps) {
  const active = isOpenStatus(task.status)
  const cancelled = task.status === "CANCELLED"
  // Task co subtask khac CANCELLED: status, progress do subtask quyet dinh, khong dat tay (R4).
  const derived = task.hasEligibleSubtasks
  const overdue =
    active && task.dueAt !== undefined && new Date(task.dueAt).getTime() < now
  const counted = subtasks.filter((subtask) => subtask.status !== "CANCELLED")
  const finished = counted.filter((subtask) => subtask.status === "DONE")

  return (
    <TaskRow
      lead={
        derived ? (
          <ExpandButton
            open={open || showSubtasks}
            what={`các subtask của ${task.title}`}
            onToggle={onToggle}
          />
        ) : (
          <DoneCircle
            title={task.title}
            state={active ? "open" : cancelled ? "cancelled" : "done"}
            disabled={busy}
            onDone={onDone}
          />
        )
      }
      title={
        <button
          type="button"
          aria-expanded={open}
          onClick={onToggle}
          className="tap-area min-w-0 cursor-pointer text-left break-words underline-offset-4 outline-none hover:underline focus-visible:underline"
        >
          {task.title}
        </button>
      }
      closed={!active}
      crossedOut={cancelled}
      meta={
        <>
          {derived ? (
            <span className="tabular-nums">
              {finished.length}/{counted.length} subtask
            </span>
          ) : (
            task.status === "IN_PROGRESS" && (
              <span className="tabular-nums">Đang làm {task.progress}%</span>
            )
          )}
          {projectName && <span>{projectName}</span>}
          {tags.map((tag) => (
            <span key={tag.id} className="inline-flex items-center gap-1">
              <ColorDot color={tag.color} className="size-2" />
              {tag.name}
            </span>
          ))}
        </>
      }
      badges={
        <>
          {derived && !active && <TaskStatusBadge status={task.status} />}
          <BlockedBadge task={task} />
          <PriorityBadge priority={task.priority} />
        </>
      }
      due={taskDue(task, today)}
      overdue={overdue}
      actions={
        <MoreMenu name={task.title}>
          {!active && (!derived || cancelled) && (
            <MenuItem disabled={busy} onClick={onReopen}>
              Mở lại
            </MenuItem>
          )}
          <MenuItem disabled={busy} onClick={onEdit}>
            Sửa
          </MenuItem>
          <MenuItem disabled={busy} onClick={onReschedule}>
            {task.dueAt ? "Đổi hạn" : "Đặt hạn"}
          </MenuItem>
          {!isSubtask && !cancelled && (
            <MenuItem disabled={busy} onClick={onAddSubtask}>
              Thêm subtask
            </MenuItem>
          )}
          {active && (
            <MenuItem disabled={busy} onClick={onCancel}>
              Hủy việc
            </MenuItem>
          )}
          <MenuSeparator />
          <MenuItem danger disabled={busy} onClick={onDelete}>
            Xóa vĩnh viễn
          </MenuItem>
        </MoreMenu>
      }
    >
      <div className="flex flex-col gap-3 pr-2 pl-9 not-empty:pt-1 not-empty:pb-3 pointer-coarse:pl-12">
        {open && <Details task={task} busy={busy} onProgress={onProgress} />}
        {panel}
      </div>
      {(open || showSubtasks) && children && (
        <div className="ml-4 border-l pb-1 pl-2">{children}</div>
      )}
    </TaskRow>
  )
}
