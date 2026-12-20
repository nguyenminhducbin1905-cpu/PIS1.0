import { useState } from "react"

import {
  createReminders,
  useAccountClock,
  useRefreshReminders,
  type ReminderInput,
  type ReminderTarget,
} from "./reminder-api"
import {
  draftMoments,
  type LocalMoment,
  type ReminderDraft,
  type ReminderPreset,
} from "./reminder-presets"

/** Gio hien tai theo mui gio tai khoan (may chu tinh); undefined khi dang tai. */
export function useAccountNow(): LocalMoment | undefined {
  const { data } = useAccountClock()
  return data ? { date: data.today, time: data.now } : undefined
}

/**
 * Trang thai nhac trong form TAO task hoac su kien. inputs la danh sach se gui sau khi luu ban ghi (SRS R12: tao nhac
 * bang API rieng sau khi task/su kien da luu).
 */
export function useReminderDraft(
  presets: ReminderPreset[],
  defaultKeys: string[] = []
) {
  const [draft, setDraft] = useState<ReminderDraft>({
    presetKeys: defaultKeys,
    custom: [],
  })
  const now = useAccountNow()
  const inputs: ReminderInput[] = draftMoments(draft, presets, now)
  return { draft, setDraft, now, inputs }
}

/** Nhac chua tao duoc sau khi luu task/su kien: con lai bao nhieu va loi lan cuoi. */
export type ReminderRetry = {
  target: ReminderTarget
  title: string
  inputs: ReminderInput[]
  error: unknown
}

/**
 * Tao nhac cho ban ghi vua luu (luong tao task hoac su kien); nhac nao chua tao duoc thi giu lai trong retry de
 * ReminderRetryNotice hien va cho thu lai. Dung chung cho trang Task va trang Lich.
 */
export function useReminderRetry() {
  const [retry, setRetry] = useState<ReminderRetry | null>(null)
  const refresh = useRefreshReminders()

  async function addReminders(
    target: ReminderTarget,
    title: string,
    inputs: ReminderInput[]
  ) {
    if (inputs.length === 0) {
      return
    }
    const result = await createReminders(target, inputs)
    void refresh()
    if (result.error !== undefined) {
      setRetry({
        target,
        title,
        inputs: inputs.slice(result.created),
        error: result.error,
      })
    }
  }

  return { retry, setRetry, addReminders }
}
