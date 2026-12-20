import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { REMINDERS_KEY } from "@/features/work/work-queries"

type Schemas = components["schemas"]

export type Reminder = Schemas["ReminderResponse"]
export type ReminderInput = Schemas["ReminderRequest"]
export type ReminderAttention = Schemas["ReminderAttentionResponse"]
export type ReminderAttentionItem = Schemas["ReminderAttentionItem"]
export type AccountClock = Schemas["AccountClockResponse"]

/** Dich cua nhac: dung mot task hoac mot su kien. */
export type ReminderTarget = { kind: "task" | "event"; id: number }

const CLOCK_KEY = ["clock"] as const

function targetUrl(target: ReminderTarget): string {
  return target.kind === "task"
    ? `/api/tasks/${target.id}/reminders`
    : `/api/events/${target.id}/reminders`
}

/** Nhac cua mot dich; chi tai khi enabled (khi panel nhac viec dang mo). */
export function useReminders(target: ReminderTarget, enabled = true) {
  return useQuery({
    queryKey: [...REMINDERS_KEY, target.kind, target.id],
    queryFn: () => api.get<Reminder[]>(targetUrl(target)),
    enabled,
  })
}

/** Ket qua tao nhieu nhac: so nhac da tao (theo thu tu) va loi o nhac ke tiep, neu co. */
export type CreateRemindersResult = { created: number; error?: unknown }

/**
 * Tao cac nhac cho mot dich vua luu (luong tao task hoac su kien, SRS R12): goi tung nhac, loi o nhac nao thi dung
 * o do. Task hoac su kien da luu van giu nguyen; noi goi hien thong bao de nguoi dung thu lai phan con lai.
 */
export async function createReminders(
  target: ReminderTarget,
  inputs: ReminderInput[]
): Promise<CreateRemindersResult> {
  let created = 0
  try {
    for (const input of inputs) {
      await api.post<Reminder>(targetUrl(target), input)
      created += 1
    }
    return { created }
  } catch (error) {
    return { created, error }
  }
}

/** So nhac se bi xoa theo khi xoa task (gom ca nhac cua subtask) hoac su kien; doc truc tiep truoc khi hoi xac nhan. */
export async function countRemindersOf(
  target: ReminderTarget
): Promise<number> {
  const url =
    target.kind === "task"
      ? `${targetUrl(target)}?includeSubtasks=true`
      : targetUrl(target)
  return (await api.get<Reminder[]>(url)).length
}

/** Sau moi thao tac tren nhac: lam moi danh sach nhac va banner. */
export function useRefreshReminders() {
  const queryClient = useQueryClient()

  return () => queryClient.invalidateQueries({ queryKey: REMINDERS_KEY })
}

export function useCreateReminder() {
  const refresh = useRefreshReminders()

  return useMutation({
    mutationFn: ({
      target,
      input,
    }: {
      target: ReminderTarget
      input: ReminderInput
    }) => api.post<Reminder>(targetUrl(target), input),
    onSuccess: refresh,
  })
}

export function useDeleteReminder() {
  const refresh = useRefreshReminders()

  return useMutation({
    mutationFn: (id: number) => api.delete(`/api/reminders/${id}`),
    onSettled: refresh,
  })
}

export function useResendReminder() {
  const refresh = useRefreshReminders()

  return useMutation({
    mutationFn: (id: number) =>
      api.post<Reminder>(`/api/reminders/${id}/resend`),
    // 409 nghia la nhac da doi trang thai o noi khac: van lam moi de hien dung.
    onSettled: refresh,
  })
}

/** Gui lai hang loat: may chu chi gui lai nhac loi con trong cua so 12 gio (R12). */
export function useResendRecentReminders() {
  const refresh = useRefreshReminders()

  return useMutation({
    mutationFn: () =>
      api.post<Schemas["ReminderBulkResponse"]>("/api/reminders/resend-recent"),
    onSettled: refresh,
  })
}

/** Xoa hang loat nhac loi da qua cua so 12 gio (giao dien hoi xac nhan kem so luong truoc khi goi). */
export function useDeleteStaleFailedReminders() {
  const refresh = useRefreshReminders()

  return useMutation({
    mutationFn: () =>
      api.post<Schemas["ReminderBulkResponse"]>(
        "/api/reminders/delete-stale-failed"
      ),
    onSettled: refresh,
  })
}

/** Nhac can chu y cho banner; tu lam moi moi phut va khi quay lai tab. */
export function useReminderAttention() {
  return useQuery({
    queryKey: [...REMINDERS_KEY, "attention"],
    queryFn: () => api.get<ReminderAttention>("/api/reminders/attention"),
    refetchInterval: 60_000,
    refetchOnWindowFocus: true,
  })
}

/**
 * Hom nay va gio hien tai theo mui gio tai khoan (may chu tinh), de tat nut chon nhanh da qua gio. Lam moi moi phut.
 */
export function useAccountClock() {
  return useQuery({
    queryKey: CLOCK_KEY,
    queryFn: () => api.get<AccountClock>("/api/clock"),
    refetchInterval: 60_000,
    staleTime: 30_000,
  })
}
