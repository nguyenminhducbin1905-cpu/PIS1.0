import { useState, type FormEvent, type ReactNode } from "react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { WorkProgress } from "@/features/work/work-progress"
import { formatDateTime } from "@/lib/format"
import { cn } from "@/lib/utils"
import { PriorityBadge, TaskStatusBadge } from "./task-badges"
import { isOpenStatus } from "./task-labels"
import type { Task } from "./task-api"

type TaskItemProps = {
  task: Task
  /** Moc "bay gio" (mili giay) de danh dau qua han; lay mot lan o trang cho on dinh. */
  now: number
  /** Ten Project, chi hien khi xem "Tat ca". */
  projectName?: string
  tagNames: string[]
  isSubtask: boolean
  busy: boolean
  onProgress: (progress: number) => void
  onDone: () => void
  onReopen: () => void
  onCancel: () => void
  onEdit: () => void
  onReschedule: () => void
  onAddSubtask: () => void
  onDelete: () => void
  /** Panel dang mo (sua, doi han, them subtask) va danh sach subtask. */
  children?: ReactNode
}

/** Dat tien do cho task la: nhap so 0 den 100 roi bam Dat. */
function ProgressControl({
  value,
  disabled,
  onSubmit,
}: {
  value: number
  disabled: boolean
  onSubmit: (progress: number) => void
}) {
  const [draft, setDraft] = useState(String(value))

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const progress = Number(draft)
    if (Number.isInteger(progress) && progress >= 0 && progress <= 100) {
      onSubmit(progress)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="flex items-center gap-1">
      <Input
        type="number"
        min={0}
        max={100}
        step={1}
        aria-label="Tiến độ (%)"
        className="h-7 w-20"
        value={draft}
        onChange={(event) => setDraft(event.target.value)}
      />
      <Button type="submit" size="sm" variant="outline" disabled={disabled}>
        Đặt
      </Button>
    </form>
  )
}

export function TaskItem({
  task,
  now,
  projectName,
  tagNames,
  isSubtask,
  busy,
  onProgress,
  onDone,
  onReopen,
  onCancel,
  onEdit,
  onReschedule,
  onAddSubtask,
  onDelete,
  children,
}: TaskItemProps) {
  const open = isOpenStatus(task.status)
  const closed = !open
  // Task co subtask khac CANCELLED: status, progress do subtask quyet dinh, khong dat tay (R4).
  const derived = task.hasEligibleSubtasks
  const overdue =
    open && task.dueAt !== undefined && new Date(task.dueAt).getTime() < now

  const details = [
    projectName,
    task.estimatedMinutes !== undefined
      ? `Ước tính ${task.estimatedMinutes} phút`
      : null,
    task.actualMinutes !== undefined
      ? `Thực tế ${task.actualMinutes} phút`
      : null,
    task.completedAt ? `Xong lúc ${formatDateTime(task.completedAt)}` : null,
    task.cancelledAt ? `Hủy lúc ${formatDateTime(task.cancelledAt)}` : null,
  ].filter(Boolean)

  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center gap-2">
        <span
          className={cn(
            "min-w-0 font-medium",
            closed && "text-muted-foreground line-through"
          )}
        >
          {task.title}
        </span>
        <TaskStatusBadge status={task.status} />
        <PriorityBadge priority={task.priority} />
      </div>

      {task.description && (
        <p className="text-sm text-muted-foreground">{task.description}</p>
      )}

      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground">
        {task.dueAt && (
          <span className={cn(overdue && "font-medium text-destructive")}>
            Hạn {formatDateTime(task.dueAt)}
            {overdue ? " (quá hạn)" : ""}
          </span>
        )}
        {details.map((text) => (
          <span key={text}>{text}</span>
        ))}
        {task.blockedByTaskId !== undefined && (
          <span
            className={cn(
              "rounded-full px-2 py-0.5",
              task.blocked
                ? "bg-destructive/10 font-medium text-destructive"
                : "bg-muted"
            )}
          >
            {task.blocked
              ? `Đang bị chặn bởi "${task.blockedByTitle ?? "?"}"`
              : `Phụ thuộc "${task.blockedByTitle ?? "?"}" (không còn chặn)`}
          </span>
        )}
        {tagNames.map((name) => (
          <span key={name} className="rounded-full bg-muted px-2 py-0.5">
            {name}
          </span>
        ))}
      </div>

      <div className="flex flex-col gap-1">
        <WorkProgress value={task.progress} />
        {derived && (
          <p className="text-xs text-muted-foreground">
            Tiến độ và trạng thái tính theo subtask.
          </p>
        )}
      </div>

      <div className="flex flex-wrap items-center gap-1">
        {open && !derived && (
          <ProgressControl
            key={task.progress}
            value={task.progress}
            disabled={busy}
            onSubmit={onProgress}
          />
        )}
        {open && !derived && (
          <Button size="sm" disabled={busy} onClick={onDone}>
            Xong
          </Button>
        )}
        {closed && (!derived || task.status === "CANCELLED") && (
          <Button
            size="sm"
            variant="outline"
            disabled={busy}
            onClick={onReopen}
          >
            Mở lại
          </Button>
        )}
        {open && (
          <Button
            size="sm"
            variant="outline"
            disabled={busy}
            onClick={onCancel}
          >
            Hủy việc
          </Button>
        )}
        <Button size="sm" variant="ghost" disabled={busy} onClick={onEdit}>
          Sửa
        </Button>
        <Button
          size="sm"
          variant="ghost"
          disabled={busy}
          onClick={onReschedule}
        >
          Đổi hạn
        </Button>
        {!isSubtask && task.status !== "CANCELLED" && (
          <Button
            size="sm"
            variant="ghost"
            disabled={busy}
            onClick={onAddSubtask}
          >
            Thêm subtask
          </Button>
        )}
        <details className="relative">
          <summary className="cursor-pointer list-none rounded-lg px-2 py-1 text-sm text-muted-foreground select-none hover:text-foreground [&::-webkit-details-marker]:hidden">
            Thêm ▾
          </summary>
          <div className="absolute z-10 mt-1 rounded-lg border bg-background p-1 shadow-md">
            <Button
              size="sm"
              variant="destructive"
              disabled={busy}
              onClick={onDelete}
            >
              Xóa vĩnh viễn
            </Button>
          </div>
        </details>
      </div>

      {children}
    </div>
  )
}
