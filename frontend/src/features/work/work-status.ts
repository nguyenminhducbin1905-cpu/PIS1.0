import type { components } from "@/lib/api/schema"

/** Trang thai chung cua Goal va Project (lay tu hop dong API, khong viet tay). */
export type WorkStatus = components["schemas"]["GoalResponse"]["status"]

/** Hanh dong doi trang thai, khop duong dan /api/goals/{id}/{action} va /api/projects/{id}/{action}. */
export type WorkAction = "complete" | "archive" | "restore" | "reopen"

export const STATUS_LABELS: Record<WorkStatus, string> = {
  ACTIVE: "Đang làm",
  COMPLETED: "Hoàn thành",
  ARCHIVED: "Đã cất",
}
