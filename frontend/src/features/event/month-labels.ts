import { dayOfWeek } from "@/lib/local-date"

/**
 * Nhan tieng Anh va gio 12 gio (AM/PM) rieng cho lich thang lon (theo yeu cau giao dien 21/12/2026). Cac trang khac van
 * dung tieng Viet va gio 24h. Viet tay, khong dung Intl, de khong phu thuoc ngon ngu cua trinh duyet.
 */
const MONTHS = [
  "January",
  "February",
  "March",
  "April",
  "May",
  "June",
  "July",
  "August",
  "September",
  "October",
  "November",
  "December",
]

const WEEKDAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"]

/** "2026-08-10" -> "August 2026". */
export function monthTitle(date: string): string {
  return `${MONTHS[Number(date.slice(5, 7)) - 1]} ${date.slice(0, 4)}`
}

/** "2026-09-01" -> "September". */
export function monthName(date: string): string {
  return MONTHS[Number(date.slice(5, 7)) - 1]
}

/** Ten ngan cua thu: "Sun" ... "Sat". */
export function weekdayShort(date: string): string {
  return WEEKDAYS[dayOfWeek(date)]
}

/** Chu nhat hoac thu Bay. */
export function isWeekend(date: string): boolean {
  const day = dayOfWeek(date)
  return day === 0 || day === 6
}

/** "16:59" -> "4:59 PM", "00:05" -> "12:05 AM", "12:00" -> "12:00 PM". */
export function to12Hour(hhmm: string): string {
  const [hours, minutes] = hhmm.split(":").map(Number)
  const suffix = hours < 12 ? "AM" : "PM"
  const hour = hours % 12 === 0 ? 12 : hours % 12
  return `${hour}:${String(minutes).padStart(2, "0")} ${suffix}`
}
