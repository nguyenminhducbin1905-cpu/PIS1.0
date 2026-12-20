import { describe, expect, it } from "vitest"

import {
  isWeekend,
  monthName,
  monthTitle,
  to12Hour,
  weekdayShort,
} from "./month-labels"

describe("month-labels", () => {
  it("ten thang va thu bang tieng Anh", () => {
    expect(monthTitle("2026-08-10")).toBe("August 2026")
    expect(monthName("2026-09-01")).toBe("September")
    expect(weekdayShort("2026-08-02")).toBe("Sun")
    expect(weekdayShort("2026-08-08")).toBe("Sat")
    expect(isWeekend("2026-08-08")).toBe(true)
    expect(isWeekend("2026-08-10")).toBe(false)
  })

  it("gio 12 gio", () => {
    expect(to12Hour("16:59")).toBe("4:59 PM")
    expect(to12Hour("00:05")).toBe("12:05 AM")
    expect(to12Hour("12:00")).toBe("12:00 PM")
    expect(to12Hour("10:54")).toBe("10:54 AM")
  })
})
