import { formatDate } from "@/lib/format"
import { addDays, hhmm } from "@/lib/local-date"

/**
 * Ham thuan cho trang Hom nay (SRS T9). Ngay gio do may chu tinh san theo mui gio tai khoan; o day chi ghep chuoi,
 * khong dung dong ho hay mui gio trinh duyet.
 */

/** So dong dau cua muc Qua han truoc nut "Hien them" (T9). */
export const OVERDUE_LIMIT = 20

export type TodayDue = {
  effectiveDueDate?: string
  effectiveDueTime?: string
  dueSource?: "OWN" | "PARENT"
}

/**
 * Nhan han hieu luc so voi hom nay: "Hạn hôm nay 23:59", "Hạn hôm qua 23:59", "Hạn ngày mai 07:00", con lai
 * "Hạn 21/12/2026 07:00". Han ke thua tu task cha them "(theo task cha)". null khi khong co han.
 */
export function dueLabel(due: TodayDue, today: string): string | null {
  if (!due.effectiveDueDate || !due.effectiveDueTime) {
    return null
  }
  const time = hhmm(due.effectiveDueTime)
  const date = due.effectiveDueDate
  const day =
    date === today
      ? "hôm nay"
      : date === addDays(today, -1)
        ? "hôm qua"
        : date === addDays(today, 1)
          ? "ngày mai"
          : formatDate(date)
  const label = `Hạn ${day} ${time}`
  return due.dueSource === "PARENT" ? `${label} (theo task cha)` : label
}

/** Han tren Lich, da nam duoi tieu de ngay: "Hạn 23:59", kem "(theo task cha)" neu ke thua. null khi khong co han. */
export function dueTimeLabel(due: TodayDue): string | null {
  if (!due.effectiveDueTime) {
    return null
  }
  const label = `Hạn ${hhmm(due.effectiveDueTime)}`
  return due.dueSource === "PARENT" ? `${label} (theo task cha)` : label
}

/** Loi cua thao tac task (Xong, Doi han) tren trang Hom nay va Lich. */
export const TASK_COMMAND_ERRORS = {
  404: "Task không còn tồn tại.",
  409: "Trạng thái đã thay đổi, trang đã được làm mới.",
}

/** Cat danh sach o limit dong dau; hidden la so dong bi an (0 khi hien du). */
export function firstRows<T>(
  rows: T[],
  showAll: boolean,
  limit: number = OVERDUE_LIMIT
): { shown: T[]; hidden: number } {
  if (showAll || rows.length <= limit) {
    return { shown: rows, hidden: 0 }
  }
  return { shown: rows.slice(0, limit), hidden: rows.length - limit }
}

type NextUpSource<T> = {
  overdue: T[]
  dueToday: T[]
  nextDays: { tasks: T[] }[]
}

/**
 * "Việc tiếp theo" o dau trang: dong dau tien theo thu tu may chu da xep (qua han, roi den han hom nay, roi ngay
 * gan nhat trong 7 ngay toi). Khong tu xep lai, khong tinh gi moi. null khi khong co viec nao co han.
 */
export function nextUp<T>(today: NextUpSource<T>): T | null {
  return (
    today.overdue[0] ??
    today.dueToday[0] ??
    today.nextDays.find((day) => day.tasks.length > 0)?.tasks[0] ??
    null
  )
}
