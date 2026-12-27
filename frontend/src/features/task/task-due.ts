import { dueLabel } from "@/features/today/today-view"
import { formatDateTime, toDateTimeLocalValue } from "@/lib/format"
import type { Task } from "./task-api"

/**
 * Han cua mot task, cung cach goi voi trang Hom nay ("Hạn hôm nay 23:59"). Ngay do may chu tinh theo mui gio tai khoan,
 * gio theo trinh duyet nhu o nhap han. Chua biet hom nay (dang tai) thi ghi day du ngay gio.
 */
export function taskDue(
  task: Pick<Task, "dueAt" | "dueLocalDate">,
  today?: string
): string | null {
  if (!task.dueAt) {
    return null
  }
  if (today === undefined || !task.dueLocalDate) {
    return `Hạn ${formatDateTime(task.dueAt)}`
  }
  return dueLabel(
    {
      effectiveDueDate: task.dueLocalDate,
      effectiveDueTime: toDateTimeLocalValue(task.dueAt).slice(11),
    },
    today
  )
}
