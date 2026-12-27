import { describe, expect, it } from "vitest"

import { nextRow } from "./row-focus"

describe("nextRow", () => {
  it("chua chon viec nao: J vao viec dau, K vao viec cuoi", () => {
    expect(nextRow(1, -1, null, 5)).toBe(0)
    expect(nextRow(-1, -1, null, 5)).toBe(4)
  })

  it("dang o mot viec thi sang viec ben canh, het danh sach thi dung", () => {
    expect(nextRow(1, 2, 2, 5)).toBe(3)
    expect(nextRow(-1, 2, 2, 5)).toBe(1)
    expect(nextRow(1, 4, 4, 5)).toBe(null)
    expect(nextRow(-1, 0, 0, 5)).toBe(null)
  })

  it("viec vua xong bien mat: J vao viec dang nam o cho do, K ve viec truoc no", () => {
    expect(nextRow(1, -1, 2, 4)).toBe(2)
    expect(nextRow(-1, -1, 2, 4)).toBe(1)
    expect(nextRow(1, -1, 4, 4)).toBe(3)
    expect(nextRow(-1, -1, 0, 4)).toBe(0)
  })

  it("trang khong co viec nao thi khong di dau", () => {
    expect(nextRow(1, -1, null, 0)).toBe(null)
    expect(nextRow(1, -1, 3, 0)).toBe(null)
  })
})
