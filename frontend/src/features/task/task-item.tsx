import type { ReactNode } from "react"

import { Button } from "@/components/ui/button"
import { ColorDot } from "@/components/ui/color-dot"
import { Menu } from "@/components/ui/menu"
import { Pill } from "@/components/ui/pill"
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
  /** Tag cua task kem mau (cham mau trong nhan). */
  tags: { id: number; name: string; color?: string }[]
  isSubtask: boolean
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
  /** Panel dang mo (sua, doi han, them subtask) va danh sach subtask. */
  children?: ReactNode
}

export function TaskItem({
  task,
  now,
  projectName,
  tags,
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

  // Tren man hinh rong: noi dung ben trai, cot tien do ben phai (ngang hang moi dong noi dung).
  return (
    <div className="flex flex-col gap-2 sm:grid sm:grid-cols-[minmax(0,1fr)_16rem] sm:gap-x-6">
      <div className="flex flex-wrap items-center gap-2 sm:col-start-1">
        <span
          className={cn(
            "min-w-0 font-medium",
            // Xong: lam diu mau (viec da hoan thanh); Huy moi gach ngang (viec bo do).
            closed && "text-muted-foreground",
            task.status === "CANCELLED" && "line-through"
          )}
        >
          {task.title}
        </span>
        <TaskStatusBadge status={task.status} />
        <PriorityBadge priority={task.priority} />
      </div>

      {task.description && (
        <p className="text-sm text-muted-foreground sm:col-start-1">
          {task.description}
        </p>
      )}

      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground sm:col-start-1">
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
          <Pill tone={task.blocked ? "danger" : "neutral"}>
            {task.blocked
              ? `Đang bị chặn bởi "${task.blockedByTitle ?? "?"}"`
              : `Phụ thuộc "${task.blockedByTitle ?? "?"}" (không còn chặn)`}
          </Pill>
        )}
        {tags.map((tag) => (
          <Pill key={tag.id} className="gap-1.5">
            {tag.color && <ColorDot color={tag.color} />}
            {tag.name}
          </Pill>
        ))}
      </div>

      <div
        className={cn(
          "flex flex-col gap-1 sm:col-start-2 sm:row-start-1 sm:self-center",
          task.description ? "sm:row-span-4" : "sm:row-span-3"
        )}
      >
        {open && !derived ? (
          // Task la dang mo: thanh keo toi 95, nut Xong ngay canh la duong toi 100% (R3).
          <div className="flex items-center gap-2">
            <WorkProgress
              value={task.progress}
              busy={busy}
              onCommit={onProgress}
            />
            <Button size="sm" disabled={busy} onClick={onDone}>
              Xong
            </Button>
          </div>
        ) : (
          <WorkProgress value={task.progress} />
        )}
        {derived && (
          <p className="text-xs text-muted-foreground">
            Tiến độ và trạng thái tính theo subtask.
          </p>
        )}
      </div>

      <div className="flex flex-wrap items-center gap-1 sm:col-start-1">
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
        <Menu label="Thêm ▾">
          <Button
            size="sm"
            variant="destructive"
            disabled={busy}
            onClick={onDelete}
          >
            Xóa vĩnh viễn
          </Button>
        </Menu>
      </div>

      <div className="flex flex-col gap-2 empty:hidden sm:col-span-2">
        {children}
      </div>
    </div>
  )
}
