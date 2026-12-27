import { TASK_STATUS_LABELS } from "@/features/task/task-labels"
import type { components } from "@/lib/api/schema"

/** Trang thai chung cua Goal va Project (lay tu hop dong API, khong viet tay). */
export type WorkStatus = components["schemas"]["GoalResponse"]["status"]

/** Hanh dong doi trang thai, khop duong dan /api/goals/{id}/{action} va /api/projects/{id}/{action}. */
export type WorkAction = "complete" | "archive" | "restore" | "reopen"

/** Cung mot tu voi trang thai cua task: khong noi luc "Xong" luc "Hoàn thành" cho cung mot dieu. */
export const STATUS_LABELS: Record<WorkStatus, string> = {
  ACTIVE: TASK_STATUS_LABELS.IN_PROGRESS,
  COMPLETED: TASK_STATUS_LABELS.DONE,
  ARCHIVED: "Đã cất",
}
