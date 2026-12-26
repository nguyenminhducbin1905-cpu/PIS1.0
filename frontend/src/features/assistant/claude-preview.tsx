import { useState } from "react"

import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Label } from "@/components/ui/label"
import { describeApiError } from "@/lib/api/errors"
import { cn } from "@/lib/utils"
import {
  useDeleteClaude,
  useSendClaude,
  type ClaudePreview,
} from "./claude-api"
import {
  CLAUDE_ERRORS_BY_CODE,
  CLAUDE_ERRORS_BY_STATUS,
  formatCount,
  formatUsd,
  toggleLine,
} from "./claude-view"

/**
 * Buoc dong y (SRS H9, BR-24): hien dung nhung gi se ra khoi nha, bo duoc tung dong, va chi gui khi bam nut. Nhung gi
 * con tich o day chinh la nhung gi Claude nhan.
 */
export function ClaudePreviewStep({
  preview,
  onCancel,
  onSent,
}: {
  preview: ClaudePreview
  onCancel: () => void
  onSent: () => void
}) {
  const send = useSendClaude()
  const discard = useDeleteClaude()
  const [removed, setRemoved] = useState<ReadonlySet<number>>(new Set())
  const lines = preview.context.split("\n")

  function handleSend() {
    send.mutate(
      { id: preview.id, removedLines: [...removed] },
      { onSuccess: onSent }
    )
  }

  function handleCancel() {
    discard.mutate(preview.id)
    onCancel()
  }

  return (
    <div className="flex flex-col gap-3 text-sm">
      <p>
        Claude sẽ nhận đúng những dòng còn tích dưới đây, không hơn. Dòng nào
        riêng tư thì cậu bỏ tích.
      </p>
      <ul className="flex max-h-[60vh] flex-col gap-1 overflow-y-auto rounded-lg border p-3 text-xs">
        {lines.map((line, index) =>
          line === "" ? (
            <li key={index} aria-hidden className="h-2 shrink-0" />
          ) : (
            <li key={index}>
              <Label
                className={cn(
                  "items-start text-xs leading-normal font-normal",
                  removed.has(index) && "text-muted-foreground line-through"
                )}
              >
                <Checkbox
                  checked={!removed.has(index)}
                  onChange={() => setRemoved(toggleLine(lines, removed, index))}
                />
                <span className="min-w-0 break-words whitespace-pre-wrap">
                  {line}
                </span>
              </Label>
            </li>
          )
        )}
      </ul>
      <p className="break-words whitespace-pre-line">
        <span className="text-muted-foreground">Câu hỏi: </span>
        {preview.question}
      </p>
      <p className="text-xs text-muted-foreground">
        Khoảng {formatCount(preview.tokens)} token. Lần này tốn nhiều nhất
        khoảng {formatUsd(preview.maxUsd)}.{" "}
        {preview.sendsLeft === 0
          ? CLAUDE_ERRORS_BY_CODE.CLAUDE_DAILY_LIMIT
          : `Hôm nay còn ${preview.sendsLeft} lượt gửi.`}
      </p>
      <div className="flex gap-2">
        <Button
          disabled={send.isPending || preview.sendsLeft === 0}
          onClick={handleSend}
        >
          {send.isPending ? "Đang gửi..." : "Gửi cho Claude"}
        </Button>
        <Button
          variant="ghost"
          disabled={send.isPending}
          onClick={handleCancel}
        >
          Hủy
        </Button>
      </div>
      {send.isError && (
        <p role="alert" className="text-destructive">
          {describeApiError(
            send.error,
            CLAUDE_ERRORS_BY_STATUS,
            CLAUDE_ERRORS_BY_CODE
          )}
        </p>
      )}
    </div>
  )
}
