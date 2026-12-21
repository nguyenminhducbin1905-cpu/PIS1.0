import { describe, expect, it } from "vitest"

import { dayNumber, isWeekend, weekdayShort } from "./month-labels"

describe("month-labels", () => {
  it("thu viet tat tieng Viet va cuoi tuan", () => {
    expect(weekdayShort("2026-08-02")).toBe("CN")
    expect(weekdayShort("2026-08-03")).toBe("T2")
    expect(weekdayShort("2026-08-08")).toBe("T7")
    expect(isWeekend("2026-08-08")).toBe(true)
    expect(isWeekend("2026-08-09")).toBe(true)
    expect(isWeekend("2026-08-10")).toBe(false)
  })

  it("ngay 1 kem thang, ngay khac chi so", () => {
    expect(dayNumber("2026-09-01")).toBe("1/9")
    expect(dayNumber("2026-12-21")).toBe("21")
    expect(dayNumber("2026-12-05")).toBe("5")
  })
})
