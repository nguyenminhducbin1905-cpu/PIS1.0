import { describe, expect, it } from "vitest"

import type { TableCount } from "./data-api"
import {
  remainingTables,
  tableLabel,
  totalRows,
  wipedTables,
} from "./data-view"

const tables: TableCount[] = [
  { name: "app_user", group: "ACCOUNT", count: 1 },
  { name: "goal", group: "DATA", count: 2 },
  { name: "task", group: "DATA", count: 0 },
  { name: "notification_log", group: "DATA", count: 1 },
]

describe("data-view", () => {
  it("chi tinh bang nhom DATA, giu tai khoan", () => {
    expect(wipedTables(tables).map((table) => table.name)).toEqual([
      "goal",
      "task",
      "notification_log",
    ])
    expect(totalRows(tables)).toBe(3)
  })

  it("bang con dong sau khi xoa", () => {
    expect(remainingTables(tables).map((table) => table.name)).toEqual([
      "goal",
      "notification_log",
    ])
    expect(
      remainingTables([{ name: "app_user", group: "ACCOUNT", count: 1 }])
    ).toEqual([])
  })

  it("ten bang chua co nhan thi hien ten goc", () => {
    expect(tableLabel("calendar_event")).toBe("Sự kiện")
    expect(tableLabel("bang_moi")).toBe("bang_moi")
  })
})
