import {
  keepPreviousData,
  useMutation,
  useQuery,
  useQueryClient,
} from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import {
  EVENTS_KEY,
  REMINDERS_KEY,
  TODAY_KEY,
} from "@/features/work/work-queries"

type Schemas = components["schemas"]

export type CalendarEvent = Schemas["EventResponse"]
export type EventInput = Schemas["EventRequest"]
export type Agenda = Schemas["AgendaResponse"]
export type AgendaDay = Schemas["AgendaDayResponse"]
export type AgendaItem = Schemas["AgendaItemResponse"]

/** Khoang xem (ngay theo mui gio tai khoan, ca hai dau bao gom). null = mac dinh cua may chu (hom nay, 31 ngay). */
export type AgendaRange = { from: string; to: string } | null

const EVENTS_URL = "/api/events"

function agendaUrl(range: AgendaRange): string {
  return range === null
    ? `${EVENTS_URL}/agenda`
    : `${EVENTS_URL}/agenda?from=${range.from}&to=${range.to}`
}

/**
 * Agenda theo ngay: may chu gom ngay theo mui gio tai khoan va tra kem today, timezone, nen giao dien khong dung
 * dong ho hay mui gio cua trinh duyet (SRS E6). Giu du lieu cu khi chuyen khoang de trang khong nhay. enabled = false
 * de cho (lich nho chua biet thang nao).
 */
export function useAgenda(range: AgendaRange, enabled = true) {
  return useQuery({
    queryKey: [...EVENTS_KEY, "agenda", range?.from ?? "default", range?.to ?? "default"],
    queryFn: () => api.get<Agenda>(agendaUrl(range)),
    placeholderData: keepPreviousData,
    enabled,
  })
}

/** Moi su kien (khong loc), dung de dem su kien se mat lien ket khi xoa task hoac Project (SRS E5). */
export function useEvents() {
  return useQuery({
    queryKey: [...EVENTS_KEY, "list"],
    queryFn: () => api.get<CalendarEvent[]>(EVENTS_URL),
  })
}

/**
 * Sau khi them/sua/xoa su kien: lam moi moi danh sach su kien (agenda moi khoang, danh sach theo task, Project) va
 * nhac viec (sua gio bat dau doi nhac dang cho, xoa su kien xoa nhac cua no, SRS R12), va trang Hom nay (SRS T6).
 */
function useRefreshEvents() {
  const queryClient = useQueryClient()

  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: EVENTS_KEY }),
      queryClient.invalidateQueries({ queryKey: REMINDERS_KEY }),
      queryClient.invalidateQueries({ queryKey: TODAY_KEY }),
    ])
}

export function useCreateEvent() {
  const refresh = useRefreshEvents()

  return useMutation({
    mutationFn: (input: EventInput) => api.post<CalendarEvent>(EVENTS_URL, input),
    onSuccess: refresh,
  })
}

export function useUpdateEvent() {
  const refresh = useRefreshEvents()

  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: EventInput }) =>
      api.put<CalendarEvent>(`${EVENTS_URL}/${id}`, input),
    onSuccess: refresh,
  })
}

export function useDeleteEvent() {
  const refresh = useRefreshEvents()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${EVENTS_URL}/${id}`),
    // Ke ca khi loi 404 (da bi xoa o noi khac) cung tai lai de danh sach dung voi may chu.
    onSettled: refresh,
  })
}
