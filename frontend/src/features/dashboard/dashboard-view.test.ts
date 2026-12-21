import { describe, expect, it } from "vitest"

import type { DashboardDay } from "./dashboard-api"
import {
  barScale,
  netParts,
  rangeFor,
  rateLabel,
  shortDate,
} from "./dashboard-view"

describe("dashboard-view", () => {
  it("khoang ket thuc o hom nay, bao gom hai dau", () => {
    expect(rangeFor("2026-12-21", 7)).toEqual({
      from: "2026-12-15",
      to: "2026-12-21",
    })
    expect(rangeFor("2027-01-05", 30)).toEqual({
      from: "2026-12-07",
      to: "2027-01-05",
    })
  })

  it("chi hien phan tram khi may chu tra", () => {
    expect(rateLabel(3, 4)).toBe("3/4")
    expect(rateLabel(3, 4, null)).toBe("3/4")
    expect(rateLabel(10, 11, 91)).toBe("10/11 (91%)")
  })

  it("chenh lech co dau va loi giai thich", () => {
    expect(netParts(3)).toEqual({ value: "+3", note: "việc tồn tăng" })
    expect(netParts(-2)).toEqual({ value: "-2", note: "việc tồn giảm" })
    expect(netParts(0)).toEqual({ value: "0", note: "không đổi" })
  })

  it("cot theo ngay lon nhat, ky trong thi 0", () => {
    const days: DashboardDay[] = [
      { date: "2026-12-20", done: 2, created: 8 },
      { date: "2026-12-21", done: 4, created: 0 },
    ]
    const scale = barScale(days)
    expect(scale(8)).toBe(100)
    expect(scale(2)).toBe(25)
    expect(barScale([{ date: "2026-12-21", done: 0, created: 0 }])(0)).toBe(0)
  })

  it("ngay ngan", () => {
    expect(shortDate("2026-12-21")).toBe("21/12")
  })
})
