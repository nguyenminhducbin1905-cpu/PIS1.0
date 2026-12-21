import { describe, expect, it } from "vitest"

import { IDLE, input, valueToCommit } from "./progress-drag"

describe("progress-drag", () => {
  it("cham vao nut keo roi nhac tay, khong keo, thi khong luu", () => {
    // Task dang 33%: trinh duyet dat nut keo o 35 nhung su kien thay doi khong chay.
    expect(valueToCommit(IDLE, 33)).toBeNull()
  })

  it("keo that thi luu gia tri cuoi", () => {
    const state = input(input(IDLE, 40, false), 55, false)
    expect(valueToCommit(state, 33)).toBe(55)
  })

  it("keo roi tra ve dung gia tri da luu thi khong goi lai", () => {
    expect(valueToCommit(input(IDLE, 40, false), 40)).toBeNull()
  })

  it("dang gui thi bo qua thay doi", () => {
    const state = input(IDLE, 60, true)
    expect(state).toBe(IDLE)
    expect(valueToCommit(state, 40)).toBeNull()
  })
})
