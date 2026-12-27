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

/** O "Làm trước" tren trang Hom nay hien toi da bay nhieu viec. */
export const FOCUS_LIMIT = 3

type PlanSource<T> = {
  dueToday: T[]
  nextDays: { date: string; tasks: T[] }[]
  inProgress: T[]
}

/**
 * Xep trang Hom nay (T9): vai viec dau tien len o "Làm trước", phan con lai giu nguyen muc cua no. Theo dung thu tu muc
 * va thu tu dong may chu da xep (T5), khong tu cham diem; viec qua han co khung rieng nen khong tinh o day. Moi viec van
 * hien dung mot lan.
 */
export function planDay<T>({ dueToday, nextDays, inProgress }: PlanSource<T>) {
  const focus = [
    ...dueToday,
    ...nextDays.flatMap((day) => day.tasks),
    ...inProgress,
  ].slice(0, FOCUS_LIMIT)
  const rest = (tasks: T[]) => tasks.filter((task) => !focus.includes(task))
  return {
    focus,
    laterToday: rest(dueToday),
    nextDays: nextDays
      .map((day) => ({ ...day, tasks: rest(day.tasks) }))
      .filter((day) => day.tasks.length > 0),
    inProgress: rest(inProgress),
  }
}

/** Mot dong thay cho bon o so: "3 việc đến hạn, 2 sự kiện. 7 ngày qua xong 8 việc." */
export function daySummary(today: {
  dueToday: unknown[]
  events: unknown[]
  doneLast7Days: number
}): string {
  const due =
    today.dueToday.length > 0
      ? `${today.dueToday.length} việc đến hạn`
      : "Không có việc đến hạn"
  const events =
    today.events.length > 0
      ? `${today.events.length} sự kiện`
      : "không có sự kiện"
  return `${due}, ${events}. 7 ngày qua xong ${today.doneLast7Days} việc.`
}
