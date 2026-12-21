import { dayOfWeek } from "@/lib/local-date"

/**
 * Nhan cua lich thang lon: tieng Viet, gio 24h, tuan bat dau thu Hai, giong lich nho va moi trang khac (chot 21/12/2026,
 * thay cho ban tieng Anh, AM/PM truoc do). Ten thang dung monthLabel cua lib/local-date.
 */
const WEEKDAYS = ["CN", "T2", "T3", "T4", "T5", "T6", "T7"]

/** Ten ngan cua thu: "T2" ... "T7", "CN". */
export function weekdayShort(date: string): string {
  return WEEKDAYS[dayOfWeek(date)]
}

/** Thu Bay hoac Chu nhat. */
export function isWeekend(date: string): boolean {
  const day = dayOfWeek(date)
  return day === 0 || day === 6
}

/** So ngay trong o: ngay 1 kem thang ("1/9") de thay ranh gioi thang, con lai chi so ngay ("21"). */
export function dayNumber(date: string): string {
  const day = Number(date.slice(8, 10))
  return day === 1 ? `1/${Number(date.slice(5, 7))}` : String(day)
}
