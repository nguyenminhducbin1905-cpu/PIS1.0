import { describe, expect, it } from "vitest"

import type { AgendaDay } from "./event-api"
import { cellEntries, cellRows } from "./month-cells"

function event(
  id: number,
  title: string,
  options: {
    allDay?: boolean
    startTime?: string
    fromYesterday?: boolean
  } = {}
) {
  return {
    event: { id, title, allDay: options.allDay ?? false },
    startTime: options.fromYesterday ? undefined : options.startTime,
    continuesFromPreviousDay: options.fromYesterday ?? false,
    continuesToNextDay: false,
  }
}

function due(id: number, title: string, time: string, eventId?: number) {
  return {
    task: { task: { id, title }, effectiveDueTime: time, overdue: false },
    eventId,
  }
}

// Chi dung cac truong ma month-cells doc; phan con lai cua kieu API khong lien quan.
function day(items: unknown[], tasks: unknown[]): AgendaDay {
  return { date: "2026-12-21", items, tasks } as unknown as AgendaDay
}

describe("cellEntries", () => {
  it("su kien theo thu tu agenda roi han task, bo task da nam trong su kien", () => {
    const entries = cellEntries(
      day(
        [
          event(1, "Cả ngày", { allDay: true }),
          event(2, "Qua đêm", { fromYesterday: true }),
          event(3, "Thể dục", { startTime: "05:00:00" }),
        ],
        [due(10, "Nộp CV", "23:59:00"), due(11, "Buổi tập", "07:00:00", 3)]
      )
    )
    expect(
      entries.map((entry) => [entry.kind, entry.time, entry.title])
    ).toEqual([
      ["event", undefined, "Cả ngày"],
      ["event", undefined, "Qua đêm"],
      ["event", "05:00", "Thể dục"],
      ["task", "23:59", "Nộp CV"],
    ])
    expect(entries[1].continuesFromPreviousDay).toBe(true)
  })
})

describe("cellRows", () => {
  it("toi da 3 dong, phan con lai thanh +N", () => {
    const rows = cellRows(
      day(
        [
          event(1, "A", { startTime: "08:00" }),
          event(2, "B", { startTime: "09:00" }),
        ],
        [due(10, "C", "10:00"), due(11, "D", "11:00"), due(12, "E", "12:00")]
      )
    )
    expect(rows.shown.map((row) => row.title)).toEqual(["A", "B", "C"])
    expect(rows.hidden).toBe(2)
  })
})
