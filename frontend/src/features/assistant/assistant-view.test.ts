import { describe, expect, it } from "vitest"

import { answerLines, matchesSearch, pageLink } from "./assistant-view"

describe("assistant-view", () => {
  it("dong ngay tren danh sach la tieu de, dong thut vao thuoc muc o tren", () => {
    const text = [
      "Tiến độ: 40%",
      "",
      "Đang mở: 2",
      "• Viết chương 2 (đang làm 30%)",
      "   Việc con: Vẽ hình",
      "• Làm bìa",
    ].join("\n")

    expect(answerLines(text)).toEqual([
      { kind: "text", text: "Tiến độ: 40%" },
      { kind: "gap", text: "" },
      { kind: "heading", text: "Đang mở: 2" },
      { kind: "item", text: "Viết chương 2 (đang làm 30%)" },
      { kind: "detail", text: "Việc con: Vẽ hình" },
      { kind: "item", text: "Làm bìa" },
    ])
  })

  it("moi ham dan toi trang co cung so lieu", () => {
    expect(pageLink({ fn: "AGENDA", text: "" })?.to).toBe("/calendar")
    expect(pageLink({ fn: "TASKS", projectId: 7, text: "" })?.to).toBe(
      "/tasks?project=7"
    )
    expect(pageLink({ fn: "TASKS", text: "" })?.to).toBe("/tasks")
  })

  it("tim trong Memory khong phan biet dau, chu hoa va thu tu cac chu", () => {
    const content = "Cô Hạnh nhận bản thảo dạng PDF gửi qua email."

    expect(matchesSearch(content, "")).toBe(true)
    expect(matchesSearch(content, " co hanh pdf ")).toBe(true)
    expect(matchesSearch(content, "EMAIL cô")).toBe(true)
    expect(matchesSearch("Bố đi giày cỡ 41.", "di giay")).toBe(true)
    expect(matchesSearch(content, "cô Hạnh Zalo")).toBe(false)
  })

  it("cau khong co du lieu va cau xa giao thi khong co link", () => {
    expect(pageLink({ fn: "NONE", text: "" })).toBeNull()
    expect(pageLink({ text: "Không có gì, thưa cậu." })).toBeNull()
  })
})
