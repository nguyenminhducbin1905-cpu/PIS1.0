import { describe, expect, it } from "vitest"

import {
  defaultEventPresetKeys,
  draftMoments,
  eventPresets,
  isPast,
  momentLabel,
  sameMoment,
  taskPresets,
} from "./reminder-presets"

// vite.config.ts dat TZ cua test la UTC+14: neu ham nao lo dung mui gio trinh duyet thi lech ngay va test do.

describe("taskPresets", () => {
  it("07:00 ngay han va 07:00 hom truoc", () => {
    expect(taskPresets("2026-12-21").map((preset) => preset.at)).toEqual([
      { date: "2026-12-21", time: "07:00" },
      { date: "2026-12-20", time: "07:00" },
    ])
  })

  it("hom truoc cua ngay dau thang la cuoi thang truoc", () => {
    expect(taskPresets("2027-01-01")[1].at).toEqual({
      date: "2026-12-31",
      time: "07:00",
    })
  })

  it("task khong co han thi khong co nut", () => {
    expect(taskPresets(undefined)).toEqual([])
  })
})

describe("eventPresets", () => {
  it("su kien co gio: truoc 15 phut va truoc 1 gio", () => {
    expect(
      eventPresets({
        allDay: false,
        startDate: "2026-12-21",
        startTime: "05:00",
      }).map((preset) => [preset.key, preset.at])
    ).toEqual([
      ["before-15", { date: "2026-12-21", time: "04:45" }],
      ["before-60", { date: "2026-12-21", time: "04:00" }],
    ])
  })

  it("su kien luc 00:10: truoc 15 phut la hom truoc", () => {
    expect(
      eventPresets({
        allDay: false,
        startDate: "2026-12-21",
        startTime: "00:10",
      })[0].at
    ).toEqual({ date: "2026-12-20", time: "23:55" })
  })

  it("su kien ca ngay chi co 07:00 ngay dien ra", () => {
    expect(
      eventPresets({ allDay: true, startDate: "2027-01-08" }).map((preset) => [
        preset.key,
        preset.at,
      ])
    ).toEqual([["day-morning", { date: "2027-01-08", time: "07:00" }]])
  })

  it("chua co gio bat dau thi khong co nut", () => {
    expect(
      eventPresets({ allDay: false, startDate: "2026-12-21", startTime: "" })
    ).toEqual([])
  })

  it("chi bat san truoc 15 phut cho su kien co gio", () => {
    expect(
      defaultEventPresetKeys({
        allDay: false,
        startDate: "2026-12-21",
        startTime: "05:00",
      })
    ).toEqual(["before-15"])
    expect(
      defaultEventPresetKeys({ allDay: true, startDate: "2026-12-21" })
    ).toEqual([])
  })
})

describe("isPast", () => {
  const now = { date: "2026-12-21", time: "07:00:00" }

  it("dung bay gio va truoc do la da qua", () => {
    expect(isPast({ date: "2026-12-21", time: "07:00" }, now)).toBe(true)
    expect(isPast({ date: "2026-12-21", time: "06:59" }, now)).toBe(true)
    expect(isPast({ date: "2026-12-20", time: "23:00" }, now)).toBe(true)
  })

  it("sau bay gio la chua qua", () => {
    expect(isPast({ date: "2026-12-21", time: "07:01" }, now)).toBe(false)
    expect(isPast({ date: "2026-12-22", time: "00:00" }, now)).toBe(false)
  })
})

describe("sameMoment va momentLabel", () => {
  it("so gio khong ke giay", () => {
    expect(
      sameMoment(
        { date: "2026-12-21", time: "07:00:00" },
        { date: "2026-12-21", time: "07:00" }
      )
    ).toBe(true)
  })

  it("hien gio truoc ngay sau", () => {
    expect(momentLabel({ date: "2026-12-21", time: "07:00:00" })).toBe(
      "07:00 21/12/2026"
    )
  })
})

describe("draftMoments", () => {
  const presets = taskPresets("2026-12-22")
  const now = { date: "2026-12-21", time: "08:00" }

  it("gop nut dang bat va gio tu nhap, bo trung", () => {
    expect(
      draftMoments(
        {
          presetKeys: ["due-morning"],
          custom: [
            { date: "2026-12-22", time: "07:00:00" },
            { date: "2026-12-21", time: "20:30" },
          ],
        },
        presets,
        now
      )
    ).toEqual([
      { date: "2026-12-22", time: "07:00" },
      { date: "2026-12-21", time: "20:30" },
    ])
  })

  it("bo moc da qua va nut khong con", () => {
    expect(
      draftMoments(
        { presetKeys: ["day-before", "before-15"], custom: [] },
        presets,
        now
      )
    ).toEqual([])
  })

  it("chua biet bay gio thi giu het", () => {
    expect(
      draftMoments(
        { presetKeys: ["day-before"], custom: [] },
        presets,
        undefined
      )
    ).toEqual([{ date: "2026-12-21", time: "07:00" }])
  })
})
