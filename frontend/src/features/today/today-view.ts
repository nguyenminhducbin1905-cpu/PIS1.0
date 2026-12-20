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
