import { describe, expect, it } from "vitest"

import {
  emptyEventValues,
  toEventRequest,
  validateEventValues,
  valuesFromEvent,
} from "./event-values"

const base = { ...emptyEventValues("2026-12-18"), title: "Họp" }

describe("validateEventValues", () => {
  it("nhan su kien co gio trong ngay", () => {
    expect(validateEventValues(base)).toBeNull()
  })

  it("can tieu de", () => {
    expect(validateEventValues({ ...base, title: "   " })).not.toBeNull()
  })

  it("ngay ket thuc truoc ngay bat dau thi loi", () => {
    expect(
      validateEventValues({ ...base, endDate: "2026-12-17" })
    ).not.toBeNull()
  })

  it("gio ket thuc truoc gio bat dau trong cung ngay thi loi", () => {
    expect(
      validateEventValues({ ...base, startTime: "23:30", endTime: "01:00" })
    ).toMatch(/qua nửa đêm/)
  })

  it("su kien qua nua dem hop le khi ngay ket thuc la hom sau", () => {
    expect(
      validateEventValues({
        ...base,
        endDate: "2026-12-19",
        startTime: "23:30",
        endTime: "01:00",
      })
    ).toBeNull()
  })

  it("ket thuc dung 00:00 hom sau hop le", () => {
    expect(
      validateEventValues({
        ...base,
        endDate: "2026-12-19",
        startTime: "22:00",
        endTime: "00:00",
      })
    ).toBeNull()
  })

  it("dai 0 phut hop le", () => {
    expect(
      validateEventValues({ ...base, startTime: "10:00", endTime: "10:00" })
    ).toBeNull()
  })

  it("co gio ma thieu gio thi loi; ca ngay thi khong can gio", () => {
    expect(validateEventValues({ ...base, endTime: "" })).not.toBeNull()
    expect(
      validateEventValues({ ...base, allDay: true, startTime: "", endTime: "" })
    ).toBeNull()
  })
})

describe("toEventRequest", () => {
  it("ca ngay khong gui gio, ngay ket thuc giu nguyen (bao gom)", () => {
    expect(
      toEventRequest({ ...base, allDay: true, endDate: "2026-12-20" })
    ).toEqual({
      title: "Họp",
      description: undefined,
      location: undefined,
      reminderNote: undefined,
      projectId: undefined,
      taskId: undefined,
      allDay: true,
      startDate: "2026-12-18",
      endDate: "2026-12-20",
      startTime: undefined,
      endTime: undefined,
    })
  })

  it("cat khoang trang, bo chuoi rong", () => {
    const request = toEventRequest({
      ...base,
      title: "  Họp  ",
      location: " ",
      description: " ghi chú ",
      reminderNote: " mang laptop ",
    })
    expect(request.title).toBe("Họp")
    expect(request.location).toBeUndefined()
    expect(request.description).toBe("ghi chú")
    expect(request.reminderNote).toBe("mang laptop")
    expect(request.startTime).toBe("09:00")
  })
})

describe("valuesFromEvent", () => {
  it("doc lai su kien tu may chu: gio bo phan giay, ca ngay khong co gio", () => {
    const timed = valuesFromEvent({
      id: 1,
      title: "A",
      allDay: false,
      startDate: "2026-12-18",
      endDate: "2026-12-19",
      startTime: "23:30:00",
      endTime: "01:00:00",
      startAt: "2026-12-18T16:30:00Z",
      endAt: "2026-12-18T18:00:00Z",
    })
    expect(timed.startTime).toBe("23:30")
    expect(timed.endTime).toBe("01:00")
    expect(timed.endDate).toBe("2026-12-19")

    const allDay = valuesFromEvent({
      id: 2,
      title: "C",
      allDay: true,
      startDate: "2026-12-18",
      endDate: "2026-12-20",
      startAt: "2026-12-17T17:00:00Z",
      endAt: "2026-12-20T17:00:00Z",
    })
    expect(allDay.startTime).toBe("")
    expect(allDay.endDate).toBe("2026-12-20")
  })
})
