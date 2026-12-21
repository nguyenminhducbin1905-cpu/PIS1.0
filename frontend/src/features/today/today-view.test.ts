import { describe, expect, it } from "vitest"

import { dueLabel, dueTimeLabel, firstRows, nextUp } from "./today-view"

describe("dueLabel", () => {
  const today = "2026-12-31"

  it("goi ten hom nay, hom qua, ngay mai", () => {
    expect(
      dueLabel(
        {
          effectiveDueDate: "2026-12-31",
          effectiveDueTime: "23:59:00",
          dueSource: "OWN",
        },
        today
      )
    ).toBe("Hạn hôm nay 23:59")
    expect(
      dueLabel(
        {
          effectiveDueDate: "2026-12-30",
          effectiveDueTime: "07:00",
          dueSource: "OWN",
        },
        today
      )
    ).toBe("Hạn hôm qua 07:00")
    expect(
      dueLabel(
        {
          effectiveDueDate: "2027-01-01",
          effectiveDueTime: "07:00",
          dueSource: "OWN",
        },
        today
      )
    ).toBe("Hạn ngày mai 07:00")
  })

  it("ngay khac ghi day du", () => {
    expect(
      dueLabel(
        {
          effectiveDueDate: "2027-01-05",
          effectiveDueTime: "09:30:00",
          dueSource: "OWN",
        },
        today
      )
    ).toBe("Hạn 05/01/2027 09:30")
  })

  it("han ke thua ghi ro theo task cha", () => {
    expect(
      dueLabel(
        {
          effectiveDueDate: "2026-12-31",
          effectiveDueTime: "23:59",
          dueSource: "PARENT",
        },
        today
      )
    ).toBe("Hạn hôm nay 23:59 (theo task cha)")
  })

  it("khong co han thi null", () => {
    expect(dueLabel({}, today)).toBeNull()
  })
})

describe("firstRows", () => {
  const rows = Array.from({ length: 23 }, (_, index) => index)

  it("cat o 20 dong va dem so dong an", () => {
    const result = firstRows(rows, false)
    expect(result.shown).toHaveLength(20)
    expect(result.hidden).toBe(3)
  })

  it("hien du khi bam hien them hoac khong qua gioi han", () => {
    expect(firstRows(rows, true)).toEqual({ shown: rows, hidden: 0 })
    expect(firstRows(rows.slice(0, 20), false).hidden).toBe(0)
  })
})

describe("dueTimeLabel", () => {
  it("chi ghi gio, kem theo task cha neu ke thua", () => {
    expect(
      dueTimeLabel({
        effectiveDueDate: "2026-12-22",
        effectiveDueTime: "23:59:00",
        dueSource: "OWN",
      })
    ).toBe("Hạn 23:59")
    expect(
      dueTimeLabel({
        effectiveDueDate: "2026-12-22",
        effectiveDueTime: "10:00",
        dueSource: "PARENT",
      })
    ).toBe("Hạn 10:00 (theo task cha)")
    expect(dueTimeLabel({})).toBeNull()
  })
})

describe("nextUp", () => {
  const day = (tasks: string[]) => ({ tasks })

  it("uu tien qua han, roi den han hom nay, roi ngay gan nhat", () => {
    expect(
      nextUp({ overdue: ["a"], dueToday: ["b"], nextDays: [day(["c"])] })
    ).toBe("a")
    expect(
      nextUp({ overdue: [], dueToday: ["b"], nextDays: [day(["c"])] })
    ).toBe("b")
    expect(
      nextUp({
        overdue: [],
        dueToday: [],
        nextDays: [day([]), day(["c", "d"])],
      })
    ).toBe("c")
  })

  it("khong co viec co han thi null", () => {
    expect(nextUp({ overdue: [], dueToday: [], nextDays: [day([])] })).toBe(
      null
    )
  })
})
