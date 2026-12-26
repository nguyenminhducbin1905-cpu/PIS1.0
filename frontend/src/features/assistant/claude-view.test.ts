import { describe, expect, it } from "vitest"

import type { ClaudeRequest } from "./claude-api"
import {
  costText,
  failureText,
  formatUsd,
  startingInput,
  toggleLine,
} from "./claude-view"

describe("startingInput", () => {
  it("opens nothing on its own", () => {
    expect(startingInput(null)).toEqual({
      question: "",
      projectId: undefined,
      openTasks: false,
      finishedTasks: false,
      calendar: false,
      taskDescriptions: false,
      rescheduleReasons: false,
      eventDetails: false,
      memoryIds: [],
    })
    expect(startingInput({ question: "a" }).openTasks).toBe(false)
  })

  it("opens only the unfinished work of the project the answer was about", () => {
    expect(startingInput({ question: "xếp lại lịch", projectId: 7 })).toEqual({
      ...startingInput(null),
      question: "xếp lại lịch",
      projectId: 7,
      openTasks: true,
    })
  })
})

describe("toggleLine", () => {
  const lines = [
    "Việc chưa xong:",
    "- Viết chương 3 | đang làm 40%",
    "  (mô tả: riêng tư)",
    "  - Vẽ sơ đồ",
    "    (lý do dời hạn: ốm)",
    "- Đưa lên máy chủ",
    "",
    "- Memory",
  ]
  const none = new Set<number>()

  it("takes the details and subtasks of a task along", () => {
    expect([...toggleLine(lines, none, 1)]).toEqual([1, 2, 3, 4])
    expect([...toggleLine(lines, none, 3)]).toEqual([3, 4])
    expect([...toggleLine(lines, none, 5)]).toEqual([5])
  })

  it("leaves the items under a heading alone", () => {
    expect([...toggleLine(lines, none, 0)]).toEqual([0])
  })

  it("brings them back together", () => {
    const removed = toggleLine(lines, none, 1)
    expect([...toggleLine(lines, removed, 1)]).toEqual([])
    expect([...toggleLine(lines, removed, 3)]).toEqual([1, 2])
  })

  it("stops at the end and at a blank line", () => {
    expect([...toggleLine(lines, none, 7)]).toEqual([7])
    expect([...toggleLine(["- a", "", "  b"], none, 0)]).toEqual([0])
  })

  it("does not change the set it was given", () => {
    const removed = new Set([5])
    toggleLine(lines, removed, 1)
    expect([...removed]).toEqual([5])
  })
})

describe("the result of a request", () => {
  const request: ClaudeRequest = {
    id: 1,
    question: "a",
    context: "b",
    status: "FAILED",
    answerCut: false,
  }

  it("quotes Claude when Claude said why", () => {
    const failed: ClaudeRequest = {
      ...request,
      failure: "REJECTED",
      failureDetail: "Your credit balance is too low",
    }
    expect(failureText(failed)).toMatch(
      /^Claude từ chối .* Claude ghi: "Your credit balance is too low"$/
    )
    expect(failureText({ ...request, failure: "BUSY" })).toBe(
      "Claude đang quá tải. Cậu thử lại sau ít phút."
    )
  })

  it("shows the cost only when there is one", () => {
    expect(costText(request)).toBeNull()
    expect(
      costText({
        ...request,
        model: "claude-sonnet-5-6",
        tokensIn: 2104,
        tokensOut: 1873,
        usd: 0.022938,
      })
    ).toBe("claude-sonnet-5-6, 2.104 token vào, 1.873 token ra, 0,023 USD")
    expect(formatUsd(0.1)).toBe("0,1 USD")
  })
})
