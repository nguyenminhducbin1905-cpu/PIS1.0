import { addDays } from "@/lib/local-date"
import type { DashboardDay, Outcomes } from "./dashboard-api"

/** Nut chon nhanh khoang xem (SRS S1). */
export const RANGE_PRESETS = [7, 30, 90] as const
export type RangePreset = (typeof RANGE_PRESETS)[number]

/** Khoang `days` ngay ket thuc o hom nay (theo may chu), bao gom ca hai dau. */
export function rangeFor(today: string, days: number) {
  return { from: addDays(today, -(days - 1)), to: today }
}

/** "2026-12-21" thanh "21/12". */
export function shortDate(date: string): string {
  return `${date.slice(8, 10)}/${date.slice(5, 7)}`
}

/**
 * Tu so tren mau so, kem phan tram khi may chu tra (mau so du lon, SRS S10). May chu gui null (khong phai thieu
 * truong) khi chua du du lieu, nen xet kieu so thay vi so voi undefined.
 */
export function rateLabel(
  numerator: number,
  denominator: number,
  rate?: number | null
): string {
  const fraction = `${numerator}/${denominator}`
  return hasRate(rate) ? `${fraction} (${rate}%)` : fraction
}

export function hasRate(rate?: number | null): rate is number {
  return typeof rate === "number"
}

export function onTimeCount(outcomes: Outcomes): number {
  return outcomes.onTimeNotPostponed + outcomes.onTimePostponed
}

/** Chenh lech viec ton trong ky (S6): duong la tang. So co dau (o so lon) va cach doc (dong phu). */
export function netParts(net: number): { value: string; note: string } {
  if (net > 0) {
    return { value: `+${net}`, note: "việc tồn tăng" }
  }
  if (net < 0) {
    return { value: `${net}`, note: "việc tồn giảm" }
  }
  return { value: "0", note: "không đổi" }
}

/** Chieu cao cot (phan tram) theo ngay co so lon nhat trong ky; ky trong thi 0. */
export function barScale(days: DashboardDay[]): (value: number) => number {
  const max = Math.max(0, ...days.map((day) => Math.max(day.done, day.created)))
  return (value) => (max === 0 ? 0 : Math.round((value / max) * 100))
}

/** Cac nhom cua khoi 2 (S7) theo thu tu hien, va nhom nao nam trong mau so. */
export const OUTCOME_GROUPS: {
  key: keyof Pick<
    Outcomes,
    | "onTimeNotPostponed"
    | "onTimePostponed"
    | "late"
    | "overdueOpen"
    | "cancelledAfterDue"
    | "cancelledBeforeDue"
    | "notYetDue"
  >
  label: string
  inDenominator: boolean
}[] = [
  {
    key: "onTimeNotPostponed",
    label: "Đúng hạn, chưa dời",
    inDenominator: true,
  },
  { key: "onTimePostponed", label: "Đúng hạn, đã dời", inDenominator: true },
  { key: "late", label: "Xong trễ", inDenominator: true },
  { key: "overdueOpen", label: "Còn mở, quá hạn", inDenominator: true },
  {
    key: "cancelledAfterDue",
    label: "Hủy sau hạn (bỏ lỡ)",
    inDenominator: true,
  },
  {
    key: "cancelledBeforeDue",
    label: "Hủy trước hạn (đổi kế hoạch)",
    inDenominator: false,
  },
  { key: "notYetDue", label: "Chưa tới hạn", inDenominator: false },
]
