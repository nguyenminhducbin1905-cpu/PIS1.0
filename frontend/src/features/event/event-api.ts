import { keepPreviousData, useQuery } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { EVENTS_KEY } from "@/features/work/work-queries"

type Schemas = components["schemas"]

export type CalendarEvent = Schemas["EventResponse"]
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
 * dong ho hay mui gio cua trinh duyet (SRS E6). Giu du lieu cu khi chuyen khoang de trang khong nhay.
 */
export function useAgenda(range: AgendaRange) {
  return useQuery({
    queryKey: [...EVENTS_KEY, "agenda", range?.from ?? "default", range?.to ?? "default"],
    queryFn: () => api.get<Agenda>(agendaUrl(range)),
    placeholderData: keepPreviousData,
  })
}
