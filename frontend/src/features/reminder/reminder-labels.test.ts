import { describe, expect, it } from "vitest"

import { autoReminderLabel } from "./reminder-labels"

describe("autoReminderLabel", () => {
  it("doi so phut truoc han sang chu", () => {
    expect(autoReminderLabel(60)).toBe("Tự động, trước hạn 1 giờ")
    expect(autoReminderLabel(30)).toBe("Tự động, trước hạn 30 phút")
  })
})
