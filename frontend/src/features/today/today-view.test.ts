import { describe, expect, it } from "vitest"

import {
  daySummary,
  dueLabel,
  dueTimeLabel,
  firstRows,
  planDay,
} from "./today-view"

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

describe("planDay", () => {
  const day = (date: string, ...tasks: string[]) => ({ date, tasks })

  it("lay toi da ba viec dau theo thu tu muc cua may chu, phan con lai giu nguyen muc", () => {
    expect(
      planDay({
        dueToday: ["a"],
        nextDays: [day("28", "b"), day("29", "c", "d")],
        inProgress: ["e"],
      })
    ).toEqual({
      focus: ["a", "b", "c"],
      laterToday: [],
      nextDays: [day("29", "d")],
      inProgress: ["e"],
    })
  })

  it("hom nay nhieu hon ba viec thi phan du nam o Con lai hom nay", () => {
    const plan = planDay({
      dueToday: ["a", "b", "c", "d", "e"],
      nextDays: [day("28", "f")],
      inProgress: [],
    })
    expect(plan.focus).toEqual(["a", "b", "c"])
    expect(plan.laterToday).toEqual(["d", "e"])
    expect(plan.nextDays).toEqual([day("28", "f")])
  })

  it("moi viec hien dung mot lan", () => {
    const source = {
      dueToday: ["a", "b"],
      nextDays: [day("28", "c"), day("30", "d")],
      inProgress: ["e", "f"],
    }
    const plan = planDay(source)
    const shown = [
      ...plan.focus,
      ...plan.laterToday,
      ...plan.nextDays.flatMap((one) => one.tasks),
      ...plan.inProgress,
    ]
    expect(shown.sort()).toEqual(["a", "b", "c", "d", "e", "f"])
  })

  it("khong co viec nao thi moi muc deu rong", () => {
    expect(planDay({ dueToday: [], nextDays: [], inProgress: [] })).toEqual({
      focus: [],
      laterToday: [],
      nextDays: [],
      inProgress: [],
    })
  })
})

describe("daySummary", () => {
  it("ghi so viec den han, su kien va so viec da xong", () => {
    expect(
      daySummary({ dueToday: [1, 2, 3], events: [1, 2], doneLast7Days: 8 })
    ).toBe("3 việc đến hạn, 2 sự kiện. 7 ngày qua xong 8 việc.")
  })

  it("ngay trong thi noi ro la khong co", () => {
    expect(daySummary({ dueToday: [], events: [], doneLast7Days: 0 })).toBe(
      "Không có việc đến hạn, không có sự kiện. 7 ngày qua xong 0 việc."
    )
  })
})
