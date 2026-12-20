import { keepPreviousData, useQuery } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type Dashboard = Schemas["DashboardResponse"]
export type Outcomes = Schemas["OutcomesResponse"]
export type DashboardDay = Schemas["DayResponse"]
export type ProjectOutcomes = Schemas["ProjectOutcomesResponse"]

export const DASHBOARD_KEY = ["dashboard"] as const

/**
 * Trang Thong ke (SRS S1): moi so do do may chu tinh. range rong thi chua goi (cho "hom nay" cua may chu). Giu so lieu
 * cu trong luc doi khoang de trang khong nhay.
 */
export function useDashboard(range: { from: string; to: string } | undefined) {
  return useQuery({
    queryKey: [...DASHBOARD_KEY, range?.from, range?.to],
    queryFn: () =>
      api.get<Dashboard>(
        `/api/dashboard?from=${range?.from ?? ""}&to=${range?.to ?? ""}`
      ),
    enabled: range !== undefined,
    placeholderData: keepPreviousData,
  })
}
