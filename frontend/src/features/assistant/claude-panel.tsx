import { useState } from "react"
import { useLocation } from "react-router"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { Markdown } from "@/components/ui/markdown"
import { describeApiError } from "@/lib/api/errors"
import { formatDateTime } from "@/lib/format"
import {
  useClaude,
  useDeleteClaude,
  usePreviewClaude,
  useWaitForClaude,
  type ClaudePreview,
  type ClaudeRequest,
} from "./claude-api"
import { ClaudeForm } from "./claude-form"
import { ClaudePreviewStep } from "./claude-preview"
import {
  CLAUDE_ERRORS_BY_CODE,
  costText,
  failureText,
  startingInput,
  type ClaudeStart,
} from "./claude-view"

function Waiting({ id }: { id: number }) {
  useWaitForClaude(id)

  return (
    <p role="status" className="text-sm text-muted-foreground">
      Đang hỏi Claude... Thường mất dưới một phút, lâu nhất 3 phút. Cậu cứ sang
      trang khác, câu trả lời vẫn được giữ ở đây.
    </p>
  )
}

/** Mot lan da gui: cau tra loi hoac ly do hong, ton bao nhieu, va dung nhung gi da gui. */
function SentRequest({ request }: { request: ClaudeRequest }) {
  const remove = useDeleteClaude()
  const waiting = request.status === "SENDING"
  const cost = costText(request)

  function handleDelete() {
    if (
      window.confirm(
        `Xóa lần hỏi này khỏi PIS? Không lấy lại được.\n\n${request.question}`
      )
    ) {
      remove.mutate(request.id)
    }
  }

  return (
    <Card className="flex flex-col gap-3">
      <div className="flex items-start justify-between gap-3">
        <h2 className="min-w-0 text-sm font-medium break-words whitespace-pre-line">
          {request.question}
        </h2>
        {!waiting && (
          <Button
            variant="destructive"
            size="sm"
            disabled={remove.isPending}
            onClick={handleDelete}
          >
            Xóa
          </Button>
        )}
      </div>
      {waiting && <Waiting id={request.id} />}
      {request.status === "FAILED" && (
        <p role="alert" className="text-sm break-words text-destructive">
          {failureText(request)}
        </p>
      )}
      {request.answer && <Markdown text={request.answer} />}
      {request.answerCut && request.answer && (
        <p className="text-sm text-destructive">
          Câu trả lời bị cắt ở đây vì đã hết số token cho phép.
        </p>
      )}
      <div className="flex flex-col gap-1 text-xs text-muted-foreground">
        <p>
          {request.sentAt && `Lúc ${formatDateTime(request.sentAt)}`}
          {cost && `. ${cost}`}
        </p>
        <details>
          <summary className="cursor-pointer">Xem nguyên văn bản gửi</summary>
          <pre className="mt-2 rounded-lg bg-muted p-3 font-sans break-words whitespace-pre-wrap">
            {`${request.context}\n\n${request.question}`}
          </pre>
        </details>
      </div>
    </Card>
  )
}

/**
 * Nut Hoi Claude (SRS H9): soan, xem truoc, dong y gui, roi doc cau tra loi. Mo tu nut duoi cau tra loi cua AI trong nha
 * thi cau hoi va Project duoc dien san. Claude chi goi y; doi han hay them viec thi chu tu lam.
 */
export function ClaudePanel() {
  const { data, isPending, isError, error } = useClaude()
  const { state } = useLocation()
  const [input, setInput] = useState(() =>
    startingInput(state as ClaudeStart | null)
  )
  const compose = usePreviewClaude()
  const [preview, setPreview] = useState<ClaudePreview | null>(null)
  // Gui xong thi khung soan gap lai, de cau tra loi dang doi nam ngay truoc mat.
  const [sentCount, setSentCount] = useState(0)

  function handleSent() {
    setPreview(null)
    setSentCount((count) => count + 1)
  }

  if (isPending) {
    return <p className="text-sm text-muted-foreground">Đang tải...</p>
  }
  if (isError) {
    return (
      <p role="alert" className="text-sm text-destructive">
        {describeApiError(error)}
      </p>
    )
  }
  return (
    <>
      {data.enabled ? (
        <CreatePanel
          key={sentCount}
          title="Hỏi Claude"
          defaultOpen={sentCount === 0}
        >
          {preview ? (
            <ClaudePreviewStep
              key={preview.id}
              preview={preview}
              onCancel={() => setPreview(null)}
              onSent={handleSent}
            />
          ) : (
            <ClaudeForm
              input={input}
              onChange={setInput}
              pending={compose.isPending}
              error={compose.error}
              onPreview={() => compose.mutate(input, { onSuccess: setPreview })}
            />
          )}
        </CreatePanel>
      ) : (
        <p className="text-sm text-muted-foreground">
          {CLAUDE_ERRORS_BY_CODE.CLAUDE_DISABLED}
        </p>
      )}
      {data.requests.map((request) => (
        <SentRequest key={request.id} request={request} />
      ))}
    </>
  )
}
