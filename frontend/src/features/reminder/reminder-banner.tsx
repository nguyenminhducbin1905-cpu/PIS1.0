import { useState } from "react"

import { Button } from "@/components/ui/button"
import { describeApiError } from "@/lib/api/errors"
import {
  useDeleteReminder,
  useDeleteStaleFailedReminders,
  useReminderAttention,
  useResendRecentReminders,
  useResendReminder,
  type ReminderAttentionItem,
} from "./reminder-api"
import { REMINDER_CONFLICTS, REMINDER_ERRORS } from "./reminder-labels"
import { momentLabel } from "./reminder-presets"

function ItemLine({ item }: { item: ReminderAttentionItem }) {
  return (
    <div className="flex min-w-0 flex-1 flex-col">
      <span className="font-medium">{item.targetTitle}</span>
      <span className="text-xs text-muted-foreground">
        {momentLabel({ date: item.reminder.date, time: item.reminder.time })}
        {item.lastMessage ? ` · ${item.lastMessage}` : ""}
      </span>
    </div>
  )
}

/**
 * Hai banner nhac viec (SRS R12): do = co nhac gui loi; vang = nhac bi bo qua vi qua gio trong 48 gio qua. Tu lam moi
 * moi phut va khi quay lai tab. Gui lai hang loat chi lay nhac loi con trong cua so 12 gio; nhac loi cu hon thi gui lai
 * tung cai hoac xoa hang loat (hoi xac nhan kem so luong).
 */
export function ReminderBanner() {
  const { data } = useReminderAttention()
  const [open, setOpen] = useState<"failed" | "late" | null>(null)
  const resend = useResendReminder()
  const remove = useDeleteReminder()
  const resendRecent = useResendRecentReminders()
  const deleteStale = useDeleteStaleFailedReminders()
  const busy =
    resend.isPending ||
    remove.isPending ||
    resendRecent.isPending ||
    deleteStale.isPending

  if (!data || (data.failed.length === 0 && data.skippedLate.length === 0)) {
    return null
  }

  const recent = data.failed.filter((item) => item.resendableInBulk).length
  const stale = data.failed.length - recent
  const actionError = [resend, remove, resendRecent, deleteStale].find(
    (mutation) => mutation.isError
  )?.error

  function resetAll() {
    resend.reset()
    remove.reset()
    resendRecent.reset()
    deleteStale.reset()
  }

  function handleDeleteStale() {
    if (
      window.confirm(
        `Xóa ${stale} nhắc việc gửi lỗi đã quá 12 giờ? Việc này không hoàn tác được.`
      )
    ) {
      resetAll()
      deleteStale.mutate()
    }
  }

  return (
    <div className="mb-4 flex flex-col gap-2">
      {data.failed.length > 0 && (
        <div className="rounded-xl border border-destructive/40 bg-destructive/5 p-3 text-sm">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="font-medium text-destructive">
              {data.failed.length} nhắc việc gửi lỗi
            </span>
            <Button
              size="sm"
              variant="ghost"
              onClick={() => setOpen(open === "failed" ? null : "failed")}
            >
              {open === "failed" ? "Thu gọn" : "Xem"}
            </Button>
          </div>
          {open === "failed" && (
            <div className="mt-2 flex flex-col gap-2">
              <div className="flex flex-wrap gap-2">
                {recent > 0 && (
                  <Button
                    size="sm"
                    disabled={busy}
                    onClick={() => {
                      resetAll()
                      resendRecent.mutate()
                    }}
                  >
                    Gửi lại {recent} nhắc trong 12 giờ qua
                  </Button>
                )}
                {stale > 0 && (
                  <Button
                    size="sm"
                    variant="destructive"
                    disabled={busy}
                    onClick={handleDeleteStale}
                  >
                    Xóa {stale} nhắc lỗi cũ
                  </Button>
                )}
              </div>
              <ul className="flex flex-col gap-2">
                {data.failed.map((item) => (
                  <li
                    key={item.reminder.id}
                    className="flex flex-wrap items-center gap-2"
                  >
                    <ItemLine item={item} />
                    <Button
                      size="xs"
                      variant="outline"
                      disabled={busy}
                      onClick={() => {
                        resetAll()
                        resend.mutate(item.reminder.id)
                      }}
                    >
                      Gửi lại
                    </Button>
                    <Button
                      size="xs"
                      variant="ghost"
                      disabled={busy}
                      onClick={() => {
                        resetAll()
                        remove.mutate(item.reminder.id)
                      }}
                    >
                      Xóa
                    </Button>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}

      {data.skippedLate.length > 0 && (
        <div className="rounded-xl border border-amber-500/40 bg-amber-500/10 p-3 text-sm">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="font-medium text-amber-800 dark:text-amber-300">
              {data.skippedLate.length} nhắc việc bị bỏ qua vì quá giờ (48 giờ
              qua)
            </span>
            <Button
              size="sm"
              variant="ghost"
              onClick={() => setOpen(open === "late" ? null : "late")}
            >
              {open === "late" ? "Thu gọn" : "Xem"}
            </Button>
          </div>
          {open === "late" && (
            <ul className="mt-2 flex flex-col gap-2">
              {data.skippedLate.map((item) => (
                <li key={item.reminder.id} className="flex items-center gap-2">
                  <ItemLine item={item} />
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      {actionError !== undefined && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(actionError, REMINDER_ERRORS, REMINDER_CONFLICTS)}
        </p>
      )}
    </div>
  )
}
