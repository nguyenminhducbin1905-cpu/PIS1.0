import { useId, useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { describeApiError } from "@/lib/api/errors"
import {
  formatDateTime,
  fromDateTimeLocalValue,
  toDateTimeLocalValue,
} from "@/lib/format"
import { useReschedules } from "./task-api"

type ReschedulePanelProps = {
  taskId: number
  currentDueAt?: string
  pending: boolean
  error: string | null
  onSubmit: (value: { dueAt?: string; reason?: string }) => void
  onClose: () => void
}

/** oldDueAt vang mat = truoc do chua co han; newDueAt vang mat = bo han. */
function describeChange(oldDueAt?: string, newDueAt?: string): string {
  const before = oldDueAt ? formatDateTime(oldDueAt) : "chưa có hạn"
  const after = newDueAt ? formatDateTime(newDueAt) : "bỏ hạn"
  return `${before} → ${after}`
}

/** Doi han (luat R10): o han rong la bo han; moi lan doi ghi mot dong lich su o backend. */
export function ReschedulePanel({
  taskId,
  currentDueAt,
  pending,
  error,
  onSubmit,
  onClose,
}: ReschedulePanelProps) {
  const [dueAt, setDueAt] = useState(
    currentDueAt === undefined ? "" : toDateTimeLocalValue(currentDueAt)
  )
  const [reason, setReason] = useState("")
  const [showHistory, setShowHistory] = useState(false)
  const history = useReschedules(taskId, showHistory)
  const formId = useId()

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    onSubmit({
      dueAt: fromDateTimeLocalValue(dueAt),
      reason: reason.trim() || undefined,
    })
  }

  return (
    <div className="flex flex-col gap-3 rounded-xl border p-3">
      <form onSubmit={handleSubmit} className="flex flex-col gap-3">
        <div className="flex flex-col gap-2">
          <Label htmlFor={`${formId}-due`}>Hạn mới</Label>
          <Input
            id={`${formId}-due`}
            type="datetime-local"
            value={dueAt}
            onChange={(event) => setDueAt(event.target.value)}
          />
          <p className="text-xs text-muted-foreground">
            Để trống và bấm Đổi hạn để bỏ hạn. Mỗi lần đổi đều được ghi lại, và
            nhắc trước hạn 1 giờ được tính lại theo hạn mới.
          </p>
        </div>
        <div className="flex flex-col gap-2">
          <Label htmlFor={`${formId}-reason`}>Lý do (không bắt buộc)</Label>
          <Input
            id={`${formId}-reason`}
            maxLength={255}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
          />
        </div>
        {error && (
          <p role="alert" className="text-sm text-destructive">
            {error}
          </p>
        )}
        <div className="flex items-center gap-2">
          <Button type="submit" disabled={pending}>
            {pending ? "Đang lưu..." : "Đổi hạn"}
          </Button>
          <Button type="button" variant="ghost" onClick={onClose}>
            Đóng
          </Button>
        </div>
      </form>

      <div className="flex flex-col gap-2">
        <Button
          type="button"
          size="sm"
          variant="ghost"
          className="self-start"
          onClick={() => setShowHistory((value) => !value)}
        >
          {showHistory ? "Ẩn lịch sử dời hạn" : "Xem lịch sử dời hạn"}
        </Button>
        {showHistory && history.isPending && (
          <p className="text-xs text-muted-foreground">Đang tải...</p>
        )}
        {showHistory && history.isError && (
          <p role="alert" className="text-xs text-destructive">
            {describeApiError(history.error)}
          </p>
        )}
        {showHistory && history.data && history.data.length === 0 && (
          <p className="text-xs text-muted-foreground">
            Chưa có lần đổi hạn nào.
          </p>
        )}
        {showHistory && history.data && history.data.length > 0 && (
          <ul className="flex flex-col gap-1 text-xs">
            {history.data.map((row) => (
              <li key={row.id} className="flex flex-col">
                <span>{describeChange(row.oldDueAt, row.newDueAt)}</span>
                <span className="text-muted-foreground">
                  {formatDateTime(row.createdAt)}
                  {row.reason ? ` · ${row.reason}` : ""}
                </span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}
