import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type TaskStatus = Schemas["TaskResponse"]["status"]
export type Priority = Schemas["TaskResponse"]["priority"]

export const TASK_STATUS_LABELS: Record<TaskStatus, string> = {
  TODO: "Chưa làm",
  IN_PROGRESS: "Đang làm",
  DONE: "Xong",
  CANCELLED: "Đã hủy",
}

export const PRIORITY_LABELS: Record<Priority, string> = {
  HIGH: "Cao",
  MEDIUM: "Trung bình",
  LOW: "Thấp",
}

/** Thu tu hien thi trong o chon: cao nhat truoc. */
export const PRIORITIES: Priority[] = ["HIGH", "MEDIUM", "LOW"]

/** Viec "mo" la TODO va IN_PROGRESS; DONE va CANCELLED la viec da dong (SRS R7). */
export function isOpenStatus(status: TaskStatus): boolean {
  return status === "TODO" || status === "IN_PROGRESS"
}
