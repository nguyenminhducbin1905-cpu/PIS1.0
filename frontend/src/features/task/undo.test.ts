import { describe, expect, it } from "vitest"

import type { Task } from "./task-api"
import { closedBy, undoSteps } from "./undo"

function task(fields: Partial<Task> = {}): Task {
  return {
    id: 7,
    title: "Nộp báo cáo",
    status: "TODO",
    priority: "MEDIUM",
    progress: 0,
    blocked: false,
    tagIds: [],
    hasEligibleSubtasks: false,
    createdAt: "2026-12-20T00:00:00Z",
    updatedAt: "2026-12-20T00:00:00Z",
    ...fields,
  }
}

describe("closedBy", () => {
  it("danh dau xong va huy thi moi hoan tac, kem tien do truoc do", () => {
    expect(
      closedBy(
        { type: "status", id: 7, status: "DONE" },
        task({ status: "IN_PROGRESS", progress: 40 })
      )
    ).toEqual({
      id: 7,
      title: "Nộp báo cáo",
      status: "IN_PROGRESS",
      progress: 40,
      how: "done",
    })
    expect(closedBy({ type: "cancel", id: 7 }, task())).toEqual({
      id: 7,
      title: "Nộp báo cáo",
      status: "TODO",
      progress: 0,
      how: "cancelled",
    })
  })

  it("thao tac khong dong viec thi khong moi", () => {
    expect(closedBy({ type: "reopen", id: 7 }, task())).toBe(null)
    expect(closedBy({ type: "progress", id: 7, progress: 50 }, task())).toBe(
      null
    )
    expect(closedBy({ type: "reschedule", id: 7 }, task())).toBe(null)
    expect(closedBy({ type: "status", id: 7, status: "TODO" }, task())).toBe(
      null
    )
  })

  it("huy task cha keo theo subtask nen khong moi", () => {
    expect(
      closedBy({ type: "cancel", id: 7 }, task({ hasEligibleSubtasks: true }))
    ).toBe(null)
  })
})

describe("undoSteps", () => {
  const closed = { id: 7, title: "x", how: "done" } as const

  it("viec chua lam thi chi can mo lai", () => {
    expect(undoSteps({ ...closed, status: "TODO", progress: 0 })).toEqual([
      { type: "reopen", id: 7 },
    ])
  })

  it("viec dang lam do thi mo lai roi dat lai phan tram cu", () => {
    expect(
      undoSteps({ ...closed, status: "IN_PROGRESS", progress: 40 })
    ).toEqual([
      { type: "reopen", id: 7 },
      { type: "progress", id: 7, progress: 40 },
    ])
  })

  it("dang lam nhung con 0% thi dat lai trang thai, vi mo lai chi ve Chua lam", () => {
    expect(
      undoSteps({ ...closed, status: "IN_PROGRESS", progress: 0 })
    ).toEqual([
      { type: "reopen", id: 7 },
      { type: "status", id: 7, status: "IN_PROGRESS" },
    ])
  })
})
