import { useRef, useState, type FormEvent } from "react"
import { Link, useLocation } from "react-router"
import { Plus } from "lucide-react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Segmented } from "@/components/ui/segmented"
import type { FocusOnArrival } from "@/components/layout/shortcuts"
import { AnswerText } from "@/features/assistant/answer-text"
import {
  useDraftChange,
  usePressChange,
  type Choice,
} from "@/features/assistant/assistant-api"
import { describeApiError } from "@/lib/api/errors"
import {
  addRequest,
  isSaved,
  readAsQuestion,
  readReply,
  type AddKind,
} from "./quick-add-view"

const KINDS: { value: AddKind; label: string }[] = [
  { value: "task", label: "Việc" },
  { value: "event", label: "Lịch" },
]

/** Xem muc vua them, va form day du khi mot cau khong du (Project, Tag, gio ket thuc nhieu ngay...). */
const PAGES: Record<AddKind, { list: string; name: string; form: string }> = {
  task: {
    list: "/tasks?project=inbox",
    name: "Xem Inbox",
    form: "/tasks?create=1",
  },
  event: { list: "/calendar", name: "Xem lịch", form: "/calendar?create=1" },
}

/** Du cho them chu mo dau ma van trong gioi han 500 ky tu cua POST /api/ai/chat. */
const MAX_LENGTH = 480

const LINK_CLASS = "font-medium text-brand-700 hover:underline"

/**
 * Go mot cau co ngay gio la xong mot viec hay mot lich, khong can mo form. May chu doc cau va soan ban nhap bang dung
 * luat cua tin nhan Telegram va trang Tro ly (SRS TG9), nen chay ca khi AI nghi va chua bam Luu thi chua ghi gi. Enter
 * de xem truoc, con tro sang nut Luu, Enter lan nua la luu.
 */
export function QuickAdd() {
  const { state } = useLocation()
  const [kind, setKind] = useState<AddKind>("task")
  const [text, setText] = useState("")
  const inputRef = useRef<HTMLInputElement>(null)
  const draft = useDraftChange()
  const press = usePressChange()

  const request = addRequest(kind, text)
  const reply = draft.data ? readReply(draft.data.answers) : null
  const asQuestion =
    reply?.type === "question" || (draft.isError && readAsQuestion(draft.error))
  // Sau khi luu thi o nhap da trong: giu loai cua cau vua gui de chi dung trang.
  const [sentKind, setSentKind] = useState<AddKind>("task")

  /** Sua cau hay doi loai thi ban nhap cu khong con dung nua. */
  function startOver() {
    draft.reset()
    press.reset()
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (text.trim() === "" || draft.isPending) {
      return
    }
    press.reset()
    setSentKind(request.kind)
    draft.mutate(request.message)
  }

  function handlePress(choice: Choice) {
    press.mutate(choice, {
      onSuccess: (answer) => {
        draft.reset()
        if (choice.action === "CANCEL") {
          press.reset()
        } else if (isSaved(answer)) {
          setText("")
        }
        inputRef.current?.focus()
      },
    })
  }

  return (
    <Card className="flex flex-col gap-2 p-2 focus-within:ring-2 focus-within:ring-ring/40">
      <form
        onSubmit={handleSubmit}
        className="flex flex-wrap items-center gap-2"
      >
        <label className="flex min-w-[min(100%,16rem)] flex-1 cursor-text items-center gap-2 pl-2">
          <Plus aria-hidden className="size-4 shrink-0 text-muted-foreground" />
          <input
            ref={inputRef}
            data-hotkey="add"
            aria-label="Thêm nhanh"
            placeholder="Thêm nhanh: nộp báo cáo 17h thứ Sáu"
            autoFocus={(state as FocusOnArrival | null)?.focus === "add"}
            autoComplete="off"
            enterKeyHint="go"
            maxLength={MAX_LENGTH}
            value={text}
            onChange={(event) => {
              setText(event.target.value)
              startOver()
            }}
            className="h-8 w-full min-w-0 bg-transparent text-base outline-none placeholder:text-muted-foreground md:text-sm pointer-coarse:h-11"
          />
        </label>
        {text.trim() !== "" && (
          <div className="ml-auto flex items-center gap-2">
            <Segmented
              label="Thêm gì"
              options={KINDS}
              value={request.kind}
              onChange={(next) => {
                setKind(next)
                startOver()
              }}
            />
            <Button type="submit" disabled={draft.isPending}>
              {draft.isPending ? "Đang soạn..." : "Xem trước"}
            </Button>
          </div>
        )}
      </form>

      <div role="status" className="flex flex-col gap-3 px-2 pb-1 empty:hidden">
        {reply?.type === "draft" && (
          <>
            <AnswerText text={reply.text} />
            <div className="flex flex-wrap gap-2">
              {reply.choices.map((choice) => (
                <Button
                  key={choice.action}
                  size="sm"
                  variant={choice.action === "SAVE" ? "default" : "outline"}
                  autoFocus={choice.action === "SAVE"}
                  disabled={press.isPending}
                  onClick={() => handlePress(choice)}
                >
                  {choice.label}
                </Button>
              ))}
            </div>
          </>
        )}
        {reply?.type === "ask" && <AnswerText text={reply.text} />}
        {asQuestion && (
          <p className="text-sm">
            Câu này nghe như một câu hỏi nên PIS chưa thêm gì. Bỏ chữ hỏi ở cuối
            câu, hoặc dùng{" "}
            <Link to={PAGES[sentKind].form} className={LINK_CLASS}>
              form đầy đủ
            </Link>
            .
          </p>
        )}
        {press.data && (
          <div className="flex flex-col items-start gap-1">
            <AnswerText text={press.data.text} />
            {isSaved(press.data) && (
              <Link
                to={PAGES[sentKind].list}
                className={`${LINK_CLASS} text-sm`}
              >
                {PAGES[sentKind].name}
              </Link>
            )}
          </div>
        )}
      </div>

      {draft.isError && !asQuestion && (
        <p role="alert" className="px-2 pb-1 text-sm text-destructive">
          {describeApiError(draft.error)}
        </p>
      )}
      {press.isError && (
        <p role="alert" className="px-2 pb-1 text-sm text-destructive">
          {describeApiError(press.error)}
        </p>
      )}
    </Card>
  )
}
