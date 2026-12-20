import type { Reminder } from "./reminder-api"

/** Trang thai nhac bang tieng Viet (SRS R12). */
export function reminderStatusLabel(reminder: Reminder): string {
  switch (reminder.status) {
    case "PENDING":
      return reminder.attempts > 0 ? "Đang thử lại" : "Chờ gửi"
    case "SENT":
      return "Đã gửi"
    case "FAILED":
      return "Gửi lỗi"
    case "SKIPPED":
      return reminder.skipReason === "LATE"
        ? "Bỏ qua (quá giờ)"
        : "Bỏ qua (việc đã đóng)"
  }
}

/** Loi cua cac thao tac nhac viec. */
export const REMINDER_ERRORS = {
  400: "Giờ nhắc đã qua hoặc thiếu ngày giờ.",
  404: "Nhắc việc hoặc việc gắn với nó không còn tồn tại.",
}

export const REMINDER_CONFLICTS: Record<string, string> = {
  REMINDER_NOT_FAILED:
    "Nhắc này không còn ở trạng thái lỗi (danh sách đã được làm mới).",
}
