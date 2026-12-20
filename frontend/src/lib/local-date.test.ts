import { describe, expect, it } from "vitest"

import {
  addDays,
  addMinutes,
  addMonths,
  monthGrid,
  dayOfWeek,
  monthLabel,
  monthStart,
  dayHeading,
  daysInclusive,
  hhmm,
  timeRangeLabel,
  weekdayLabel,
} from "./local-date"

// vite.config.ts dat TZ cua test la Pacific/Kiritimati (UTC+14): neu ham nao lo dung mui gio trinh duyet
// (new Date("YYYY-MM-DD"), toISOString().slice) thi ket qua lech ngay va test do.

describe("addDays", () => {
  it("cong tru trong thang", () => {
    expect(addDays("2026-12-16", 1)).toBe("2026-12-17")
    expect(addDays("2026-12-16", -1)).toBe("2026-12-15")
    expect(addDays("2026-12-16", 0)).toBe("2026-12-16")
  })

  it("qua thang va qua nam", () => {
    expect(addDays("2026-12-31", 1)).toBe("2027-01-01")
    expect(addDays("2027-01-01", -1)).toBe("2026-12-31")
    expect(addDays("2026-12-16", 31)).toBe("2027-01-16")
  })

  it("nam nhuan", () => {
    expect(addDays("2028-02-28", 1)).toBe("2028-02-29")
    expect(addDays("2028-03-01", -1)).toBe("2028-02-29")
    expect(addDays("2027-02-28", 1)).toBe("2027-03-01")
  })

  it("tu choi chuoi khong dung dinh dang", () => {
    expect(() => addDays("16/12/2026", 1)).toThrow()
  })
})

describe("daysInclusive", () => {
  it("dem ca hai dau", () => {
    expect(daysInclusive("2026-12-16", "2026-12-16")).toBe(1)
    expect(daysInclusive("2026-12-16", "2027-01-15")).toBe(31)
    expect(daysInclusive("2028-01-01", "2028-12-31")).toBe(366)
  })
})

describe("weekdayLabel va dayHeading", () => {
  it("dung thu cua ngay lich, khong lech do mui gio", () => {
    expect(weekdayLabel("2026-12-16")).toBe("Thứ Tư")
    expect(weekdayLabel("2026-12-20")).toBe("Chủ nhật")
    expect(weekdayLabel("2026-12-21")).toBe("Thứ Hai")
    expect(dayHeading("2026-12-16")).toBe("Thứ Tư, 16/12/2026")
  })
})

describe("timeRangeLabel", () => {
  const timed = {
    allDay: false,
    continuesFromPreviousDay: false,
    continuesToNextDay: false,
  }

  it("su kien ca ngay", () => {
    expect(
      timeRangeLabel({
        allDay: true,
        continuesFromPreviousDay: true,
        continuesToNextDay: true,
      })
    ).toBe("Cả ngày")
  })

  it("su kien trong ngay, ke ca 00:30", () => {
    expect(
      timeRangeLabel({ ...timed, startTime: "00:30:00", endTime: "01:30:00" })
    ).toBe("00:30–01:30")
  })

  it("su kien dai 0 phut chi hien mot gio", () => {
    expect(
      timeRangeLabel({ ...timed, startTime: "10:00", endTime: "10:00" })
    ).toBe("10:00")
  })

  it("su kien qua nua dem: hai nua o hai ngay", () => {
    expect(
      timeRangeLabel({
        ...timed,
        startTime: "23:30:00",
        continuesToNextDay: true,
      })
    ).toBe("23:30 → hôm sau")
    expect(
      timeRangeLabel({
        ...timed,
        endTime: "01:00:00",
        continuesFromPreviousDay: true,
      })
    ).toBe("hôm trước → 01:00")
  })

  it("ket thuc dung 00:00 hom sau la het ngay, khong lan sang hom sau", () => {
    expect(timeRangeLabel({ ...timed, startTime: "22:00:00" })).toBe(
      "22:00 → hết ngày"
    )
  })

  it("ngay giua cua su kien co gio keo dai nhieu ngay", () => {
    expect(
      timeRangeLabel({
        ...timed,
        continuesFromPreviousDay: true,
        continuesToNextDay: true,
      })
    ).toBe("hôm trước → hôm sau")
  })

  it("hhmm bo phan giay", () => {
    expect(hhmm("07:05:00")).toBe("07:05")
    expect(hhmm("07:05")).toBe("07:05")
  })
})

describe("addMinutes", () => {
  it("tru 15 phut trong ngay", () => {
    expect(addMinutes("2026-12-21", "05:00", -15)).toEqual({
      date: "2026-12-21",
      time: "04:45",
    })
  })

  it("lui qua nua dem sang hom truoc", () => {
    expect(addMinutes("2026-12-21", "00:10", -15)).toEqual({
      date: "2026-12-20",
      time: "23:55",
    })
  })

  it("tien qua nua dem va qua dau nam", () => {
    expect(addMinutes("2026-12-31", "23:30", 60)).toEqual({
      date: "2027-01-01",
      time: "00:30",
    })
  })

  it("nhan gio co giay", () => {
    expect(addMinutes("2026-12-21", "07:00:00", -60)).toEqual({
      date: "2026-12-21",
      time: "06:00",
    })
  })
})

describe("thang", () => {
  it("ngay dau thang va cong tru thang qua nam", () => {
    expect(monthStart("2026-12-20")).toBe("2026-12-01")
    expect(addMonths("2026-12-01", 1)).toBe("2027-01-01")
    expect(addMonths("2027-01-01", -1)).toBe("2026-12-01")
    expect(addMonths("2026-01-01", -13)).toBe("2024-12-01")
    expect(monthLabel("2026-12-20")).toBe("Tháng 12/2026")
  })

  it("luoi thang 12/2026 bat dau thu Hai 30/11, ket thuc Chu nhat 03/01", () => {
    const weeks = monthGrid("2026-12-20")
    expect(weeks).toHaveLength(5)
    expect(weeks[0][0]).toBe("2026-11-30")
    expect(weeks[0][1]).toBe("2026-12-01")
    expect(weeks[4][6]).toBe("2027-01-03")
    expect(weeks.every((week) => week.length === 7)).toBe(true)
  })

  it("thang bat dau dung thu Hai va ket thuc dung Chu nhat thi khong them ngay", () => {
    // 02/2026: 01/02 la Chu nhat; 06/2026: 01/06 la thu Hai, 30/06 la thu Ba.
    expect(monthGrid("2026-06-15")[0][0]).toBe("2026-06-01")
    const february = monthGrid("2026-02-10")
    expect(february[0][0]).toBe("2026-01-26")
    expect(february[february.length - 1][6]).toBe("2026-03-01")
  })

  it("luoi thang bat dau Chu nhat cho lich thang lon", () => {
    // 01/08/2026 la thu Bay, 31/08/2026 la thu Hai.
    const august = monthGrid("2026-08-10", 0)
    expect(august).toHaveLength(6)
    expect(august[0][0]).toBe("2026-07-26")
    expect(august[0][6]).toBe("2026-08-01")
    expect(august[5][6]).toBe("2026-09-05")
    expect(dayOfWeek("2026-08-02")).toBe(0)
    // Thang bat dau dung Chu nhat thi khong them ngay truoc.
    expect(monthGrid("2026-02-10", 0)[0][0]).toBe("2026-02-01")
  })
})
