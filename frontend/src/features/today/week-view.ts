import { addDays, daysInclusive, hhmm } from "@/lib/local-date"

/**
 * Ham thuan cho hai the moi cua trang Hom nay (21/12/2026): khoi luong viec co han trong tuan va su kien sap dien ra.
 * Chi dem va sap lai du lieu may chu da tra (Hom nay, agenda); ngay gio la chuoi theo mui gio tai khoan, khong dung
 * dong ho hay mui gio trinh duyet.
 */

export type DayLoad = { date: string; count: number; isToday: boolean }

/**
 * So viec co han tung ngay tu hom nay den 7 ngay sau (8 cot): hom nay la do dai dueToday, cac ngay sau la do dai
 * nextDays cua ngay do (ngay khong co trong nextDays la 0). Viec qua han khong tinh (da co o so rieng).
 */
export function weekLoad(
  today: string,
  dueTodayCount: number,
  nextDays: { date: string; tasks: unknown[] }[]
): DayLoad[] {
  const byDate = new Map(nextDays.map((day) => [day.date, day.tasks.length]))
  return Array.from({ length: 8 }, (_, offset) => {
    const date = addDays(today, offset)
    return {
      date,
      count: offset === 0 ? dueTodayCount : (byDate.get(date) ?? 0),
      isToday: offset === 0,
    }
  })
}

type UpcomingSource = {
  date: string
  items: {
    event: { id: number; title: string; allDay: boolean }
    startTime?: string
    endTime?: string
    continuesFromPreviousDay: boolean
  }[]
}[]

export type UpcomingEvent = {
  key: string
  title: string
  date: string
  startTime: string
  endTime?: string
  /** So phut tu "bay gio" cua may chu den luc bat dau (>= 0). */
  minutesUntil: number
}

function minutesOfDay(time: string): number {
  const [hours, minutes] = hhmm(time).split(":").map(Number)
  return hours * 60 + minutes
}

/**
 * Su kien co gio sap bat dau, theo thu tu agenda: bo su kien ca ngay, phan noi tiep tu hom truoc, va su kien da bat
 * dau. Khoang cach tinh bang ngay (chuoi) va gio dia phuong do may chu tra, nen khong phu thuoc mui gio trinh duyet.
 */
export function upcomingEvents(
  days: UpcomingSource,
  today: string,
  now: string
): UpcomingEvent[] {
  const nowMinutes = minutesOfDay(now)
  return days.flatMap((day) =>
    day.items.flatMap((item) => {
      if (
        item.event.allDay ||
        item.continuesFromPreviousDay ||
        item.startTime === undefined ||
        item.startTime === null
      ) {
        return []
      }
      const dayOffset = daysInclusive(today, day.date) - 1
      const minutesUntil =
        dayOffset * 1440 + minutesOfDay(item.startTime) - nowMinutes
      if (dayOffset < 0 || minutesUntil < 0) {
        return []
      }
      return [
        {
          key: `${item.event.id}-${day.date}`,
          title: item.event.title,
          date: day.date,
          startTime: hhmm(item.startTime),
          endTime:
            typeof item.endTime === "string" ? hhmm(item.endTime) : undefined,
          minutesUntil,
        },
      ]
    })
  )
}

/** "Bắt đầu ngay", "45 phút", "5 giờ 26 phút", "2 ngày 3 giờ". */
export function countdownLabel(minutes: number): string {
  if (minutes < 1) {
    return "Bắt đầu ngay"
  }
  if (minutes < 60) {
    return `${minutes} phút`
  }
  if (minutes < 1440) {
    const hours = Math.floor(minutes / 60)
    const rest = minutes % 60
    return rest === 0 ? `${hours} giờ` : `${hours} giờ ${rest} phút`
  }
  const days = Math.floor(minutes / 1440)
  const hours = Math.floor((minutes % 1440) / 60)
  return hours === 0 ? `${days} ngày` : `${days} ngày ${hours} giờ`
}
