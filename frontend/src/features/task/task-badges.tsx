import { Pill, type PillTone } from "@/components/ui/pill"
import type { Task } from "./task-api"
import {
  PRIORITY_LABELS,
  TASK_STATUS_LABELS,
  type Priority,
  type TaskStatus,
} from "./task-labels"

const STATUS_TONES: Record<TaskStatus, PillTone> = {
  TODO: "neutral",
  IN_PROGRESS: "brand",
  DONE: "success",
  CANCELLED: "danger",
}

const PRIORITY_TONES: Record<Priority, PillTone> = {
  HIGH: "danger",
  MEDIUM: "neutral",
  LOW: "neutral",
}

export function TaskStatusBadge({ status }: { status: TaskStatus }) {
  return <Pill tone={STATUS_TONES[status]}>{TASK_STATUS_LABELS[status]}</Pill>
}

/** Muc trung binh la mac dinh nen khong hien de danh sach do ron. */
export function PriorityBadge({ priority }: { priority: Priority }) {
  if (priority === "MEDIUM") {
    return null
  }
  return (
    <Pill tone={PRIORITY_TONES[priority]}>
      Ưu tiên {PRIORITY_LABELS[priority].toLowerCase()}
    </Pill>
  )
}

/** Viec dang phai cho mot viec khac (SRS R14): chi la nhan, van danh dau xong duoc. */
export function BlockedBadge({ task }: { task: Task }) {
  return task.blocked ? (
    <Pill tone="danger">Đang bị chặn bởi "{task.blockedByTitle ?? "?"}"</Pill>
  ) : null
}
