import { formatDateRange, formatInstantDate } from "@/lib/format"

type WorkDates = {
  startDate?: string
  dueDate?: string
  completedAt?: string
}

/** Dong phu cua Goal va Project: khoang ngay va ngay xong (neu co); chuoi rong thi khong hien. */
export function workMeta({ startDate, dueDate, completedAt }: WorkDates) {
  const range = formatDateRange(startDate, dueDate)
  if (!completedAt) {
    return range ?? ""
  }
  const day = formatInstantDate(completedAt)
  return range ? `${range}, xong ngày ${day}` : `Xong ngày ${day}`
}
