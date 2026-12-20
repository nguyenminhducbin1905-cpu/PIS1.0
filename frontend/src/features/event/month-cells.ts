import { firstRows } from "@/features/today/today-view"
import { hhmm } from "@/lib/local-date"
import type { AgendaDay } from "./event-api"

/** So dong toi da trong mot o cua lich thang truoc "+N" (buoc 6b.3). */
export const CELL_LIMIT = 3

/** Mot dong trong o ngay: su kien (theo thu tu agenda) hoac han task khong gan su kien cung ngay (SRS T11). */
export type CellEntry = {
  key: string
  kind: "event" | "task"
  /** "HH:mm"; vang mat voi su kien ca ngay hoac keo dai tu hom truoc. */
  time?: string
  title: string
  allDay: boolean
  continuesFromPreviousDay: boolean
}

/**
 * Cac dong cua mot o ngay: su kien truoc (ca ngay, keo dai tu hom truoc, roi theo gio, dung thu tu agenda E6), roi han
 * task theo gio han. Task gan mot su kien cung ngay khong co dong rieng: no nam trong su kien do (T11).
 */
export function cellEntries(day: AgendaDay): CellEntry[] {
  const events: CellEntry[] = day.items.map((item) => ({
    key: `e${item.event.id}`,
    kind: "event",
    time:
      item.event.allDay || !item.startTime ? undefined : hhmm(item.startTime),
    title: item.event.title,
    allDay: item.event.allDay,
    continuesFromPreviousDay: item.continuesFromPreviousDay,
  }))
  const tasks: CellEntry[] = day.tasks
    .filter((due) => due.eventId === undefined)
    .map((due) => ({
      key: `t${due.task.task.id}`,
      kind: "task",
      time: due.task.effectiveDueTime
        ? hhmm(due.task.effectiveDueTime)
        : undefined,
      title: due.task.task.title,
      allDay: false,
      continuesFromPreviousDay: false,
    }))
  return [...events, ...tasks]
}

/** Dong hien trong o va so dong bi an ("+N"). */
export function cellRows(day: AgendaDay, limit: number = CELL_LIMIT) {
  return firstRows(cellEntries(day), false, limit)
}
