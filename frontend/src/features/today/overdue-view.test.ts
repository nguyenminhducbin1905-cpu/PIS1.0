import { describe, expect, it } from "vitest"

import { lateLabel, moveDays, triage } from "./overdue-view"

const item = (id: number) => ({ task: { id } })
const NONE = new Set<number>()

describe("triage", () => {
  it("bat dau o viec dau tien", () => {
    expect(triage([item(1), item(2), item(3)], NONE, NONE)).toEqual({
      current: item(1),
      position: 1,
      total: 3,
    })
  })

  it("xu ly xong thi may chu bo viec do, tong so khong doi", () => {
    expect(triage([item(2), item(3)], new Set([1]), NONE)).toEqual({
      current: item(2),
      position: 2,
      total: 3,
    })
  })

  it("bo qua thi sang viec sau, viec do van con qua han", () => {
    const skipped = new Set([1])
    expect(triage([item(1), item(2), item(3)], skipped, skipped)).toEqual({
      current: item(2),
      position: 2,
      total: 3,
    })
  })

  it("het viec thi khong con viec hien tai", () => {
    expect(triage([], new Set([1, 2]), NONE).current).toBe(null)
    expect(triage([item(1)], new Set([1, 2]), new Set([1])).current).toBe(null)
  })

  it("hoan tac thi viec quay lai, tong so van dung", () => {
    expect(triage([item(1), item(3)], new Set([1, 2]), NONE)).toEqual({
      current: item(1),
      position: 2,
      total: 3,
    })
  })
})

describe("moveDays", () => {
  it("giu gio cu cua han", () => {
    expect(moveDays("2026-12-31", "16:36:00", "21:00:00")).toEqual([
      { label: "Hôm nay", date: "2026-12-31", time: "21:00" },
      { label: "Ngày mai", date: "2027-01-01", time: "21:00" },
      { label: "Tuần sau", date: "2027-01-07", time: "21:00" },
    ])
  })

  it("doi sang hom nay ma gio cu da qua thi lay cuoi ngay", () => {
    const [today, tomorrow] = moveDays("2026-12-27", "16:36", "06:00")
    expect(today.time).toBe("23:59")
    expect(tomorrow.time).toBe("06:00")
  })
})

describe("lateLabel", () => {
  it("dem so ngay tu ngay han", () => {
    expect(lateLabel("2026-12-12", "2026-12-27")).toBe("trễ 15 ngày")
    expect(lateLabel("2026-12-26", "2026-12-27")).toBe("trễ 1 ngày")
    expect(lateLabel("2026-12-27", "2026-12-27")).toBe("vừa trễ")
  })
})
