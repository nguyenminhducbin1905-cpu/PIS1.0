import { describe, expect, it } from "vitest"

import { matchesSearch } from "./search"

describe("matchesSearch", () => {
  it("moi chu dang go deu phai co, khong phan biet hoa thuong, dau va thu tu", () => {
    const content = "Cô Hạnh nhận bản thảo dạng PDF gửi qua email."

    expect(matchesSearch(content, "")).toBe(true)
    expect(matchesSearch(content, " co hanh pdf ")).toBe(true)
    expect(matchesSearch(content, "EMAIL cô")).toBe(true)
    expect(matchesSearch("Bố đi giày cỡ 41.", "di giay")).toBe(true)
    expect(matchesSearch(content, "cô Hạnh Zalo")).toBe(false)
  })
})
