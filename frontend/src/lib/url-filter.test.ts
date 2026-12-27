import { describe, expect, it } from "vitest"

import { parseChoice, parseIdFilter } from "./url-filter"

describe("parseIdFilter", () => {
  it("thieu tham so la Tat ca", () => {
    expect(parseIdFilter(null, ["inbox"], [1, 2])).toBe(null)
  })

  it("nhan tu khoa cho phep", () => {
    expect(parseIdFilter("inbox", ["inbox"], [1])).toBe("inbox")
    expect(parseIdFilter("none", ["none"])).toBe("none")
  })

  it("nhan id co trong danh sach, bo id khong con ton tai", () => {
    expect(parseIdFilter("2", [], [1, 2])).toBe("2")
    expect(parseIdFilter("9", [], [1, 2])).toBe(null)
  })

  it("danh sach chua tai thi tam nhan id dang so", () => {
    expect(parseIdFilter("9", [], undefined)).toBe("9")
  })

  it("chuoi la, so am, so 0, so co chu thi la Tat ca", () => {
    for (const raw of ["abc", "-1", "0", "02", "3x", "", "all"]) {
      expect(parseIdFilter(raw, ["inbox"], undefined)).toBe(null)
    }
  })
})

describe("parseChoice", () => {
  it("nhan dung gia tri trong danh sach, con lai la khong loc", () => {
    expect(parseChoice("HIGH", ["HIGH", "LOW"])).toBe("HIGH")
    for (const raw of [null, "", "high", "MEDIUM"]) {
      expect(parseChoice(raw, ["HIGH", "LOW"])).toBe(null)
    }
  })
})
