import { describe, expect, it } from "vitest"

import { taskDue } from "./task-due"

describe("taskDue", () => {
  // Tao tu gio dia phuong cua may chay test, nen dung o moi mui gio.
  const dueAt = new Date(2026, 11, 27, 21, 5).toISOString()

  it("goi ten ngay nhu trang Hom nay", () => {
    expect(taskDue({ dueAt, dueLocalDate: "2026-12-27" }, "2026-12-27")).toBe(
      "Hạn hôm nay 21:05"
    )
    expect(taskDue({ dueAt, dueLocalDate: "2026-12-27" }, "2026-12-20")).toBe(
      "Hạn 27/12/2026 21:05"
    )
  })

  it("chua biet hom nay thi van ghi du ngay gio", () => {
    const text = taskDue({ dueAt, dueLocalDate: "2026-12-27" })
    expect(text).toContain("21:05")
    expect(text).toContain("27/12")
  })

  it("khong co han thi null", () => {
    expect(taskDue({}, "2026-12-27")).toBe(null)
  })
})
