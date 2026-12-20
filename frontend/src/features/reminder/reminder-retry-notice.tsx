import { useState } from "react"

import { Button } from "@/components/ui/button"
import { describeApiError } from "@/lib/api/errors"
import { createReminders, useRefreshReminders } from "./reminder-api"
import type { ReminderRetry } from "./reminder-hooks"
import { REMINDER_ERRORS } from "./reminder-labels"
import { momentLabel } from "./reminder-presets"

/**
 * Task hoac su kien da luu nhung mot so nhac chua tao duoc (SRS R12). Ban ghi giu nguyen; "Thu lai" chi gui cac nhac
 * con lai. Hien o dau trang nen thay duoc ca khi ban ghi nam ngoai pham vi dang xem.
 */
export function ReminderRetryNotice({
  retry,
  onChange,
}: {
  retry: ReminderRetry
  /** null = da tao het hoac nguoi dung bo qua. */
  onChange: (next: ReminderRetry | null) => void
}) {
  const [pending, setPending] = useState(false)
  const refresh = useRefreshReminders()

  async function handleRetry() {
    setPending(true)
    const result = await createReminders(retry.target, retry.inputs)
    setPending(false)
    void refresh()
    onChange(
      result.error === undefined
        ? null
        : {
            ...retry,
            inputs: retry.inputs.slice(result.created),
            error: result.error,
          }
    )
  }

  return (
    <div
      role="alert"
      className="flex flex-col gap-2 rounded-lg border border-destructive/40 bg-destructive/5 p-3 text-sm"
    >
      <p>
        Đã lưu "{retry.title}" nhưng chưa tạo được {retry.inputs.length} nhắc
        việc ({retry.inputs.map(momentLabel).join(", ")}):{" "}
        {describeApiError(retry.error, REMINDER_ERRORS)}
      </p>
      <div className="flex items-center gap-2">
        <Button size="sm" disabled={pending} onClick={handleRetry}>
          {pending ? "Đang thử lại..." : "Thử lại"}
        </Button>
        <Button
          size="sm"
          variant="ghost"
          disabled={pending}
          onClick={() => onChange(null)}
        >
          Bỏ qua
        </Button>
      </div>
    </div>
  )
}
