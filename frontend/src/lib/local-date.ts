/**
 * Ham thuan tren ngay lich dang chuoi "YYYY-MM-DD" (ngay theo mui gio TAI KHOAN, do may chu tra ve).
 * Khong dung mui gio trinh duyet: moi phep tinh di qua Date.UTC va cac ham getUTC*, nen ket qua giong nhau
 * o moi mui gio. Khong dung toISOString().slice(0, 10) (o UTC+7 no tra ve ngay hom truoc cua 00:00 dia phuong).
 */

const DAY_MS = 24 * 60 * 60 * 1000

const WEEKDAYS = [
  "Chủ nhật",
  "Thứ Hai",
  "Thứ Ba",
  "Thứ Tư",
  "Thứ Năm",
  "Thứ Sáu",
  "Thứ Bảy",
]

function toUtcMillis(date: string): number {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(date)
  if (!match) {
    throw new Error(`Ngày không hợp lệ: ${date}`)
  }
  return Date.UTC(Number(match[1]), Number(match[2]) - 1, Number(match[3]))
}

function pad(value: number): string {
  return String(value).padStart(2, "0")
}

function fromUtcMillis(millis: number): string {
  const day = new Date(millis)
  return `${day.getUTCFullYear()}-${pad(day.getUTCMonth() + 1)}-${pad(day.getUTCDate())}`
}

/** Cong (hoac tru, khi days am) so ngay vao mot ngay lich. */
export function addDays(date: string, days: number): string {
  return fromUtcMillis(toUtcMillis(date) + days * DAY_MS)
}

/**
 * Cong (hoac tru, khi minutes am) so phut vao mot moc ngay gio dia phuong "YYYY-MM-DD" + "HH:mm" (hoac "HH:mm:ss").
 * Tra ve ngay va gio "HH:mm" moi, qua nua dem thi sang ngay khac. Tinh tren Date.UTC nen khong phu thuoc mui gio
 * trinh duyet (gio la gio cua tai khoan, Viet Nam khong co gio mua he).
 */
export function addMinutes(
  date: string,
  time: string,
  minutes: number
): { date: string; time: string } {
  const match = /^(\d{2}):(\d{2})/.exec(time)
  if (!match) {
    throw new Error(`Giờ không hợp lệ: ${time}`)
  }
  const millis =
    toUtcMillis(date) +
    (Number(match[1]) * 60 + Number(match[2]) + minutes) * 60 * 1000
  const moment = new Date(millis)
  return {
    date: fromUtcMillis(millis),
    time: `${pad(moment.getUTCHours())}:${pad(moment.getUTCMinutes())}`,
  }
}

/** So ngay tu from den to, ca hai dau bao gom (from = to la 1). */
export function daysInclusive(from: string, to: string): number {
  return Math.round((toUtcMillis(to) - toUtcMillis(from)) / DAY_MS) + 1
}

/** Ngay dau thang cua mot ngay lich: "2026-12-20" -> "2026-12-01". */
export function monthStart(date: string): string {
  toUtcMillis(date)
  return `${date.slice(0, 7)}-01`
}

/** Cong (hoac tru) so thang vao mot ngay dau thang; tra ve ngay dau thang moi. */
export function addMonths(monthFirst: string, months: number): string {
  const day = new Date(toUtcMillis(monthFirst))
  return fromUtcMillis(
    Date.UTC(day.getUTCFullYear(), day.getUTCMonth() + months, 1)
  )
}

/** "Tháng 12/2026" cho mot ngay bat ky trong thang. */
export function monthLabel(date: string): string {
  const [year, month] = date.split("-")
  return `Tháng ${Number(month)}/${year}`
}

/**
 * Luoi lich thang: moi phan tu la mot tuan 7 ngay "YYYY-MM-DD", tu dau tuan chua ngay 1 den cuoi tuan chua ngay cuoi
 * thang, gom ca ngay cua thang truoc, thang sau. Mac dinh tuan bat dau thu Hai (cach dung o Viet Nam, lich nho);
 * weekStartsOn = 0 la Chu nhat (lich thang lon).
 */
export function monthGrid(date: string, weekStartsOn: 0 | 1 = 1): string[][] {
  const first = monthStart(date)
  const last = addDays(addMonths(first, 1), -1)
  const startOffset =
    (new Date(toUtcMillis(first)).getUTCDay() - weekStartsOn + 7) % 7
  const endOffset =
    6 - ((new Date(toUtcMillis(last)).getUTCDay() - weekStartsOn + 7) % 7)
  const start = addDays(first, -startOffset)
  const total = daysInclusive(start, addDays(last, endOffset))
  const weeks: string[][] = []
  for (let index = 0; index < total; index += 7) {
    weeks.push(
      Array.from({ length: 7 }, (_, offset) => addDays(start, index + offset))
    )
  }
  return weeks
}

/** Thu trong tuan cua mot ngay lich: 0 = Chu nhat ... 6 = thu Bay. */
export function dayOfWeek(date: string): number {
  return new Date(toUtcMillis(date)).getUTCDay()
}

/** Ten thu trong tuan cua mot ngay lich, vi du "Thứ Tư". */
export function weekdayLabel(date: string): string {
  return WEEKDAYS[new Date(toUtcMillis(date)).getUTCDay()]
}

/** Tieu de mot ngay, vi du "Thứ Tư, 16/12/2026". */
export function dayHeading(date: string): string {
  const [year, month, day] = date.split("-")
  return `${weekdayLabel(date)}, ${day}/${month}/${year}`
}

/** "HH:mm:ss" hoac "HH:mm" sang "HH:mm". */
export function hhmm(time: string): string {
  return time.slice(0, 5)
}

/** Phan thoi gian cua mot muc agenda tren mot ngay (khop AgendaItemResponse cua backend). */
export type AgendaTiming = {
  allDay: boolean
  startTime?: string
  endTime?: string
  continuesFromPreviousDay: boolean
  continuesToNextDay: boolean
}

/**
 * Nhan gio cua mot muc tren mot ngay. Backend da tinh san theo mui gio tai khoan: startTime vang mat la bat dau
 * tu hom truoc, endTime vang mat la keo sang hom sau hoac ket thuc dung 00:00 hom sau (het ngay).
 */
export function timeRangeLabel(timing: AgendaTiming): string {
  if (timing.allDay) {
    return "Cả ngày"
  }
  const start = timing.startTime ? hhmm(timing.startTime) : "hôm trước"
  const end = timing.endTime
    ? hhmm(timing.endTime)
    : timing.continuesToNextDay
      ? "hôm sau"
      : "hết ngày"
  if (timing.startTime && timing.endTime && start === end) {
    return start
  }
  if (timing.startTime && timing.endTime) {
    return `${start}–${end}`
  }
  return `${start} → ${end}`
}
