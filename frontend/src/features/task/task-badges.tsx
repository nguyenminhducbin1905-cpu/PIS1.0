import { cn } from "@/lib/utils"
import {
  PRIORITY_LABELS,
  TASK_STATUS_LABELS,
  type Priority,
  type TaskStatus,
} from "./task-labels"

const STATUS_STYLES: Record<TaskStatus, string> = {
  TODO: "bg-muted text-muted-foreground",
  IN_PROGRESS: "bg-primary/10 text-primary",
  DONE: "bg-emerald-500/15 text-emerald-700 dark:text-emerald-400",
  CANCELLED: "bg-destructive/10 text-destructive",
}

const PRIORITY_STYLES: Record<Priority, string> = {
  HIGH: "bg-destructive/10 text-destructive",
  MEDIUM: "bg-muted text-muted-foreground",
  LOW: "bg-muted text-muted-foreground",
}

export function TaskStatusBadge({ status }: { status: TaskStatus }) {
  return (
    <span
      className={cn(
        "shrink-0 rounded-full px-2 py-0.5 text-xs font-medium",
        STATUS_STYLES[status]
      )}
    >
      {TASK_STATUS_LABELS[status]}
    </span>
  )
}

/** Muc trung binh la mac dinh nen khong hien de danh sach do ron. */
export function PriorityBadge({ priority }: { priority: Priority }) {
  if (priority === "MEDIUM") {
    return null
  }
  return (
    <span
      className={cn(
        "shrink-0 rounded-full px-2 py-0.5 text-xs font-medium",
        PRIORITY_STYLES[priority]
      )}
    >
      Ưu tiên {PRIORITY_LABELS[priority].toLowerCase()}
    </span>
  )
}
