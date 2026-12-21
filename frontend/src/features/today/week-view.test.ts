import { describe, expect, it } from "vitest"

import { countdownLabel, upcomingEvents, weekLoad } from "./week-view"

describe("weekLoad", () => {
  it("8 cot tu hom nay, ngay vang mat la 0", () => {
    const load = weekLoad("2026-12-30", 3, [
      { date: "2026-12-31", tasks: [1, 2] },
      { date: "2027-01-02", tasks: [1] },
    ])
    expect(load.map((day) => day.date)).toEqual([
      "2026-12-30",
      "2026-12-31",
      "2027-01-01",
      "2027-01-02",
      "2027-01-03",
      "2027-01-04",
      "2027-01-05",
      "2027-01-06",
    ])
    expect(load.map((day) => day.count)).toEqual([3, 2, 0, 1, 0, 0, 0, 0])
    expect(load.map((day) => day.isToday)).toEqual([
      true,
      false,
      false,
      false,
      false,
      false,
      false,
      false,
    ])
  })
})

describe("upcomingEvents", () => {
  const item = (
    id: number,
    startTime?: string,
    extra: { allDay?: boolean; continues?: boolean; endTime?: string } = {}
  ) => ({
    event: { id, title: `e${id}`, allDay: extra.allDay ?? false },
    startTime,
    endTime: extra.endTime,
    continuesFromPreviousDay: extra.continues ?? false,
  })

  it("bo ca ngay, phan noi tiep, va su kien da bat dau; tinh phut qua ngay", () => {
    const events = upcomingEvents(
      [
        {
          date: "2026-12-31",
          items: [
            item(1, "08:00:00"),
            item(2, "14:00:00", { endTime: "15:00:00" }),
            item(3, undefined, { allDay: true }),
          ],
        },
        {
          date: "2027-01-01",
          items: [
            item(4, "00:30:00", { continues: true }),
            item(5, "09:15:00"),
          ],
        },
      ],
      "2026-12-31",
      "13:34:20"
    )
    expect(events.map((event) => event.title)).toEqual(["e2", "e5"])
    expect(events[0]).toMatchObject({
      startTime: "14:00",
      endTime: "15:00",
      minutesUntil: 26,
    })
    expect(events[1].minutesUntil).toBe(1440 - 814 + 555)
  })

  it("su kien bat dau dung phut hien tai van la sap dien ra", () => {
    const events = upcomingEvents(
      [{ date: "2026-12-31", items: [item(1, "13:34:00")] }],
      "2026-12-31",
      "13:34:59"
    )
    expect(events[0].minutesUntil).toBe(0)
  })
})

describe("countdownLabel", () => {
  it("doi phut sang chu", () => {
    expect(countdownLabel(0)).toBe("Bắt đầu ngay")
    expect(countdownLabel(45)).toBe("45 phút")
    expect(countdownLabel(120)).toBe("2 giờ")
    expect(countdownLabel(326)).toBe("5 giờ 26 phút")
    expect(countdownLabel(1440)).toBe("1 ngày")
    expect(countdownLabel(3060)).toBe("2 ngày 3 giờ")
  })
})
