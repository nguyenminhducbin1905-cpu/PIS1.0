import { Button } from "@/components/ui/button"
import { describeApiError } from "@/lib/api/errors"
import { cn } from "@/lib/utils"
import {
  useCreateReminder,
  useDeleteReminder,
  useReminders,
  useResendReminder,
  type ReminderTarget,
} from "./reminder-api"
import { CustomMomentInput } from "./reminder-draft"
import { useAccountNow } from "./reminder-hooks"
import {
  autoReminderLabel,
  REMINDER_CONFLICTS,
  REMINDER_ERRORS,
  reminderStatusLabel,
} from "./reminder-labels"
import {
  isPast,
  momentLabel,
  sameMoment,
  type ReminderPreset,
} from "./reminder-presets"

/**
 * Nhac cua mot task hoac su kien DA LUU (panel Sua): them, xoa, gui lai co hieu luc ngay, khong can bam Luu. Nut chon
 * nhanh tinh theo han/gio bat dau da luu. Khong sua nhac: xoa roi tao lai (SRS R12).
 */
export function ReminderManager({
  target,
  presets,
}: {
  target: ReminderTarget
  presets: ReminderPreset[]
}) {
  const { data: reminders, isPending, isError, error } = useReminders(target)
  const now = useAccountNow()
  const create = useCreateReminder()
  const remove = useDeleteReminder()
  const resend = useResendReminder()
  const busy = create.isPending || remove.isPending || resend.isPending

  const pending = (reminders ?? []).filter(
    (reminder) => reminder.status === "PENDING"
  )
  const actionError = create.isError
    ? create.error
    : remove.isError
      ? remove.error
      : resend.isError
        ? resend.error
        : null

  function add(at: { date: string; time: string }) {
    remove.reset()
    resend.reset()
    create.mutate({ target, input: at })
  }

  return (
    <section className="flex flex-col gap-2 border-t pt-3">
      <h3 className="text-sm font-medium">Nhắc việc</h3>
      <p className="text-xs text-muted-foreground">
        Thêm, xóa nhắc có hiệu lực ngay, không cần bấm Lưu. Đổi hạn hoặc giờ bắt
        đầu thì nhắc đang chờ tự dời theo.
        {target.kind === "task" &&
          " Nhắc tự động trước hạn đã xóa thì chỉ có lại khi đổi hạn."}
      </p>

      {isPending && (
        <p className="text-xs text-muted-foreground">Đang tải...</p>
      )}
      {isError && (
        <p role="alert" className="text-xs text-destructive">
          {describeApiError(error, REMINDER_ERRORS)}
        </p>
      )}
      {reminders && reminders.length === 0 && (
        <p className="text-xs text-muted-foreground">Chưa có nhắc nào.</p>
      )}
      {reminders && reminders.length > 0 && (
        <ul className="flex flex-col gap-1">
          {reminders.map((reminder) => (
            <li
              key={reminder.id}
              className="flex flex-wrap items-center gap-2 text-sm"
            >
              <span className="tabular-nums">
                {momentLabel({ date: reminder.date, time: reminder.time })}
              </span>
              {reminder.minutesBeforeDue !== undefined && (
                <span className="text-xs text-muted-foreground">
                  {autoReminderLabel(reminder.minutesBeforeDue)}
                </span>
              )}
              <span
                className={cn(
                  "rounded-full px-2 py-0.5 text-xs",
                  reminder.status === "FAILED"
                    ? "bg-destructive/10 text-destructive"
                    : "bg-muted text-muted-foreground"
                )}
              >
                {reminderStatusLabel(reminder)}
              </span>
              {reminder.status === "FAILED" && (
                <Button
                  type="button"
                  size="xs"
                  variant="outline"
                  disabled={busy}
                  onClick={() => {
                    create.reset()
                    remove.reset()
                    resend.mutate(reminder.id)
                  }}
                >
                  Gửi lại
                </Button>
              )}
              <Button
                type="button"
                size="xs"
                variant="ghost"
                disabled={busy}
                onClick={() => {
                  create.reset()
                  resend.reset()
                  remove.mutate(reminder.id)
                }}
              >
                Xóa
              </Button>
            </li>
          ))}
        </ul>
      )}

      {presets.length > 0 && (
        <div className="flex flex-wrap gap-2">
          {presets.map((preset) => {
            const past = now !== undefined && isPast(preset.at, now)
            const exists = pending.some((reminder) =>
              sameMoment(
                { date: reminder.date, time: reminder.time },
                preset.at
              )
            )
            return (
              <Button
                key={preset.key}
                type="button"
                size="sm"
                variant="outline"
                disabled={busy || past || exists}
                title={momentLabel(preset.at)}
                onClick={() => add(preset.at)}
              >
                + {preset.label}
                {past ? " (đã qua)" : exists ? " (đã có)" : ""}
              </Button>
            )
          })}
        </div>
      )}
      <CustomMomentInput
        now={now}
        disabled={busy}
        addLabel="Thêm nhắc"
        onAdd={add}
      />

      {actionError !== null && (
        <p role="alert" className="text-xs text-destructive">
          {describeApiError(actionError, REMINDER_ERRORS, REMINDER_CONFLICTS)}
        </p>
      )}
    </section>
  )
}
