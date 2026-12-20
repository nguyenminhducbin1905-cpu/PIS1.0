import { useQuery } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { TODAY_KEY } from "@/features/work/work-queries"

type Schemas = components["schemas"]

export type Today = Schemas["TodayResponse"]
export type TodayTask = Schemas["TodayTaskResponse"]
export type TodayEvent = Schemas["TodayEventResponse"]

/**
 * Trang Hom nay (SRS T1 den T9). Tu lam moi moi phut va khi quay lai tab, nen tab mo qua dem tu sang ngay moi
 * theo "today" cua may chu. Moi thao tac tren task, su kien cung lam moi (useRefreshWork, useRefreshEvents).
 */
export function useToday() {
  return useQuery({
    queryKey: TODAY_KEY,
    queryFn: () => api.get<Today>("/api/today"),
    refetchInterval: 60_000,
    refetchOnWindowFocus: true,
  })
}
