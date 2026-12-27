import { addDays, daysInclusive, hhmm } from "@/lib/local-date"

/** Ham thuan cho khung "Xử lý lần lượt" cac viec qua han (SRS T9). */

type WithId = { task: { id: number } }

/**
 * Dang o viec nao. Viec xu ly xong thi may chu khong tra ve nua, nen viec hien tai la viec dau tien con trong danh sach
 * ma chua bam Bo qua. seen gom ca viec da xu ly lan da bo qua, de dem "3 / 13" ma khong nhay khi danh sach ngan lai.
 */
export function triage<T extends WithId>(
  items: T[],
  seen: ReadonlySet<number>,
  skipped: ReadonlySet<number>
): { current: T | null; position: number; total: number } {
  const left = items.filter((item) => !skipped.has(item.task.id))
  const total = new Set([...seen, ...items.map((item) => item.task.id)]).size
  return {
    current: left[0] ?? null,
    position: total - left.length + 1,
    total,
  }
}

export type MoveDay = { label: string; date: string; time: string }

/** Doi sang hom nay ma gio cu da qua thi lay cuoi ngay, neu khong viec lai qua han ngay lap tuc. */
const END_OF_DAY = "23:59"

/** Ba ngay chon nhanh de doi han. Giu gio trong ngay cua han cu; ngay gio theo may chu, khong theo trinh duyet. */
export function moveDays(
  today: string,
  now: string,
  dueTime: string = END_OF_DAY
): MoveDay[] {
  const time = hhmm(dueTime)
  return [
    {
      label: "Hôm nay",
      date: today,
      time: time > hhmm(now) ? time : END_OF_DAY,
    },
    { label: "Ngày mai", date: addDays(today, 1), time },
    { label: "Tuần sau", date: addDays(today, 7), time },
  ]
}

/** "trễ 15 ngày"; han trong hom nay thi "vừa trễ". */
export function lateLabel(dueDate: string, today: string): string {
  const days = daysInclusive(dueDate, today) - 1
  return days > 0 ? `trễ ${days} ngày` : "vừa trễ"
}
