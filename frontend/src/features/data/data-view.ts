import type { TableCount } from "./data-api"

/**
 * Ten hien thi cua tung bang. Bang moi chua co ten thi hien ten bang nguyen goc (khong an di): danh sach bang do
 * may chu quyet dinh (SRS D1), giao dien chi dat ten.
 */
const TABLE_LABELS: Record<string, string> = {
  app_user: "Tài khoản",
  goal: "Goal",
  project: "Project",
  task: "Task",
  tag: "Tag",
  task_tag: "Gắn tag cho task",
  calendar_event: "Sự kiện",
  reminder: "Nhắc việc",
  notification_log: "Nhật ký gửi tin",
  task_reschedule_history: "Lịch sử đổi hạn",
  suggestion: "Đề xuất",
  ai_log: "Nhật ký hỏi AI",
  memory: "Memory",
  claude_request: "Câu hỏi gửi Claude",
}

export function tableLabel(name: string): string {
  return TABLE_LABELS[name] ?? name
}

/** Cac bang bi Xoa toan bo (nhom DATA); nhom ACCOUNT duoc giu. */
export function wipedTables(tables: TableCount[]): TableCount[] {
  return tables.filter((table) => table.group === "DATA")
}

/** Tong so dong se mat (hoac da mat) khi Xoa toan bo. */
export function totalRows(tables: TableCount[]): number {
  return wipedTables(tables).reduce((sum, table) => sum + table.count, 0)
}

/** Bang nhom DATA con dong sau khi xoa (SRS D10: tin dang gui luc xoa co the ghi them nhat ky). */
export function remainingTables(tables: TableCount[]): TableCount[] {
  return wipedTables(tables).filter((table) => table.count > 0)
}

/** Ma loi cua Xoa toan bo (SRS D8). */
export const WIPE_ERRORS_BY_CODE: Record<string, string> = {
  WIPE_DISABLED: "Xóa toàn bộ đang tắt trên máy chủ này.",
  CONFIRMATION_MISMATCH: "Tên môi trường không đúng. Gõ đúng tên hiện ở trên.",
  PASSWORD_MISMATCH: "Mật khẩu không đúng.",
}

export const WIPE_ERRORS_BY_STATUS: Record<number, string> = {
  400: "Thiếu tên môi trường hoặc mật khẩu.",
}
