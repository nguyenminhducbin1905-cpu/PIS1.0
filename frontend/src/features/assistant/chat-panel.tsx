import { useEffect, useRef, useState, type FormEvent } from "react"
import { Link } from "react-router"
import { CircleQuestionMark } from "lucide-react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Popover } from "@/components/ui/popover"
import { describeApiError } from "@/lib/api/errors"
import { cn } from "@/lib/utils"
import { AnswerText } from "./answer-text"
import {
  useAsk,
  useChange,
  useConversation,
  type Answer,
  type Choice,
  type Exchange,
  type Source,
} from "./assistant-api"
import { ASK_ERRORS_BY_CODE, pageLink, SOURCE_PAGES } from "./assistant-view"
import { useClaude } from "./claude-api"
import type { ClaudeStart } from "./claude-view"
import { useSaveDraft } from "./memory-api"
import { MemoryForm } from "./memory-form"

const EXAMPLES = [
  "Hôm nay còn việc gì?",
  "Việc nào đang trễ?",
  "Tuần sau có lịch gì?",
  "7 ngày qua xong được mấy việc?",
]

const LINK_CLASS =
  "self-start text-sm font-medium text-brand-700 hover:underline"

/** Cac doan 4B da dua vao (BR-23): nguyen van, de doi chieu voi cau tra loi. */
function Sources({ sources }: { sources: Source[] }) {
  return (
    <div className="flex flex-col gap-1 text-xs text-muted-foreground">
      <p>Dựa vào:</p>
      <ul className="flex flex-col gap-1">
        {sources.map((source) => (
          <li key={`${source.kind} ${source.text}`}>
            <Link
              to={SOURCE_PAGES[source.kind].to}
              className="font-medium text-brand-700 hover:underline"
            >
              {SOURCE_PAGES[source.kind].label}
            </Link>
            : {source.text}
          </li>
        ))}
      </ul>
    </div>
  )
}

/** Dieu chu vua nho ghi lai (SRS H12): sua duoc, va chi luu khi bam Luu. */
function MemoryDraft({
  content,
  askedAt,
}: {
  content: string
  askedAt: number
}) {
  const { save, saved } = useSaveDraft(askedAt)

  if (saved) {
    return (
      <p role="status" className="text-sm">
        Đã lưu vào Memory: {saved.content}
      </p>
    )
  }
  return (
    <MemoryForm
      initial={content}
      submitLabel="Lưu"
      pending={save.isPending}
      error={save.error}
      onSubmit={(edited) => save.mutate(edited)}
    />
  )
}

/** Cac nut cua ban nhap thay doi (SRS TG9): chi nut Luu moi ghi vao so. */
function ChangeButtons({
  choices,
  press,
}: {
  choices: Choice[]
  press: ReturnType<typeof useChange>["press"]
}) {
  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-wrap gap-2">
        {choices.map((choice) => (
          <Button
            key={`${choice.action} ${choice.draftId}`}
            variant={choice.action === "SAVE" ? "default" : "outline"}
            disabled={press.isPending}
            onClick={() => press.mutate(choice)}
          >
            {choice.label}
          </Button>
        ))}
      </div>
      {press.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(press.error)}
        </p>
      )}
    </div>
  )
}

/** Mot phan cua cau tra loi (SRS H4): "Tôi hiểu" noi ro da xem gi, roi noi dung, roi nguon hoac trang tuong ung. */
function AnswerPart({
  answer: asked,
  askedAt,
  index,
}: {
  answer: Answer
  askedAt: number
  index: number
}) {
  const { press, latest } = useChange(askedAt, index)
  const answer = latest ?? asked
  const link = pageLink(answer)
  return (
    <section className="flex flex-col gap-2 py-3 first:pt-0 last:pb-0">
      {answer.understood && (
        <p className="text-xs text-muted-foreground">
          Tôi hiểu: {answer.understood}
        </p>
      )}
      <AnswerText text={answer.text} />
      {answer.memoryDraft && (
        <MemoryDraft content={answer.memoryDraft} askedAt={askedAt} />
      )}
      {answer.choices && (
        <ChangeButtons choices={answer.choices} press={press} />
      )}
      {answer.sources && answer.sources.length > 0 && (
        <Sources sources={answer.sources} />
      )}
      {link && (
        <Link to={link.to} className={LINK_CLASS}>
          {link.label}
        </Link>
      )}
    </section>
  )
}

/**
 * Nho Claude lam viec AI trong nha khong lam noi (SRS H9): mang cau hoi va Project sang phan Claude, chua gui gi. AI nghi
 * thi cang can, nen loi cung co nut nay; lenh, cau xa giao va ban nhap Memory thi khong.
 */
function AskClaude({ exchange }: { exchange: Exchange }) {
  const { data: claude } = useClaude()
  const answers = exchange.data?.answers.filter((answer) => answer.fn)

  if (!claude?.enabled || !exchange.variables || answers?.length === 0) {
    return null
  }
  const start: ClaudeStart = {
    question: exchange.variables,
    projectId: answers?.find((answer) => answer.projectId)?.projectId,
  }
  return (
    <Link to="/assistant?view=claude" state={start} className={LINK_CLASS}>
      Hỏi Claude
    </Link>
  )
}

function Reply({ exchange }: { exchange: Exchange }) {
  if (exchange.status === "pending") {
    return (
      <p className="text-sm text-muted-foreground">
        Đang hỏi AI... Câu đầu tiên sau lúc nghỉ có thể mất khoảng 10 giây.
      </p>
    )
  }
  if (exchange.status === "error") {
    return (
      <Card className="w-full max-w-3xl">
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(exchange.error, {}, ASK_ERRORS_BY_CODE)}
        </p>
      </Card>
    )
  }
  return (
    <Card className="flex w-full max-w-3xl flex-col divide-y">
      {exchange.data?.answers.map((answer, index) => (
        <AnswerPart
          key={index}
          answer={answer}
          askedAt={exchange.submittedAt}
          index={index}
        />
      ))}
    </Card>
  )
}

/** Nut "?" canh o nhap: nhung gi hoi duoc, nho duoc. Can thi mo, khong chiem cho cua cuoc tro chuyen. */
function Help({ claudeEnabled }: { claudeEnabled: boolean }) {
  return (
    <Popover
      title="Hỏi và nhờ được những gì"
      className="w-96"
      trigger={
        <Button
          type="button"
          variant="ghost"
          size="icon"
          className="text-muted-foreground pointer-coarse:min-w-11"
          aria-label="Hỏi và nhờ được những gì"
        >
          <CircleQuestionMark />
        </Button>
      }
    >
      <p>
        Hỏi về việc, lịch, số liệu và những điều đã ghi trong Memory bằng câu
        bình thường, có dấu hay không dấu đều được.
      </p>
      <p>
        Muốn tôi nhớ điều gì, cậu gõ: nhớ giúp tôi là tiệm in đóng cửa lúc 18h.
      </p>
      <p>
        Muốn thêm hay dời lịch, cậu gõ: thêm lịch họp nhóm 15h đến 16h30 thứ Ba,
        nhắc trước 30 phút, dặn mang laptop. Tôi soạn sẵn, cậu bấm Lưu thì tôi
        mới ghi.
      </p>
      <p>
        Muốn trò chuyện hay xin một lời khuyên, cậu cứ nói như với một người
        bạn.
      </p>
      <p className="text-muted-foreground">
        AI chạy trên máy bàn ở nhà: câu hỏi không gửi ra ngoài và không được lưu
        lại, chỉ mấy câu gần nhất được nhớ trong 30 phút để tiếp chuyện. Lúc AI
        nghỉ, các lệnh /homnay, /tre, /tuan vẫn dùng được.
        {claudeEnabled &&
          " Việc khó thì bấm Hỏi Claude dưới câu trả lời: cậu xem trước rồi mới gửi."}
      </p>
    </Popover>
  )
}

/**
 * Hoi bang cau binh thuong, may chu tra loi (SRS H1 den H6). Phan nay chi hien, khong tu tinh hay doan gi. Chua hoi gi
 * thi o nhap nam tren cung kem bon cau goi y; hoi roi thi o nhap bam day man hinh nhu moi khung chat.
 */
export function ChatPanel() {
  const ask = useAsk()
  const conversation = useConversation()
  const { data: claude } = useClaude()
  const [question, setQuestion] = useState("")
  const newestRef = useRef<HTMLLIElement>(null)

  const newest = conversation.at(-1)
  const waiting = newest?.status === "pending"
  const empty = conversation.length === 0

  // Co cau hoi moi, hoac cau tra loi vua ve: dua cau hoi do len dau man hinh de doc cau tra loi tu dong dau.
  useEffect(() => {
    newestRef.current?.scrollIntoView({ block: "start" })
  }, [newest?.submittedAt, newest?.status])

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    if (waiting) {
      return
    }
    ask.mutate(question.trim())
    setQuestion("")
  }

  // Ba phan luon nam dung thu tu nay, nen o nhap giu nguyen con tro khi chuyen tu trang trong sang cuoc tro chuyen.
  return (
    <div className="flex flex-col gap-4">
      {empty ? (
        <h2 className="pt-6 text-xl font-semibold tracking-tight sm:pt-12">
          Cậu chủ cần gì?
        </h2>
      ) : (
        <ol
          aria-live="polite"
          aria-label="Cuộc trò chuyện"
          className="flex flex-col gap-6"
        >
          {conversation.map((exchange) => (
            <li
              key={exchange.submittedAt}
              ref={exchange === newest ? newestRef : undefined}
              className="flex scroll-mt-4 flex-col gap-2"
            >
              <p className="max-w-[min(85%,36rem)] self-end rounded-2xl bg-accent px-4 py-2 text-sm text-accent-foreground">
                {exchange.variables}
              </p>
              <Reply exchange={exchange} />
              {exchange.status !== "pending" && (
                <AskClaude exchange={exchange} />
              )}
            </li>
          ))}
        </ol>
      )}

      <form
        onSubmit={handleSubmit}
        className={cn(
          "flex items-center gap-2",
          !empty && "sticky bottom-(--tabbar) bg-background pt-2 pb-4"
        )}
      >
        <Input
          aria-label="Câu hỏi"
          placeholder="Hỏi trợ lý..."
          value={question}
          onChange={(event) => setQuestion(event.target.value)}
          maxLength={500}
          autoComplete="off"
          enterKeyHint="send"
          className="bg-card"
        />
        <Help claudeEnabled={claude?.enabled ?? false} />
        <Button type="submit" disabled={waiting || question.trim() === ""}>
          Hỏi
        </Button>
      </form>

      {empty && (
        <div className="flex flex-wrap gap-2">
          {EXAMPLES.map((example) => (
            <Button
              key={example}
              variant="outline"
              className="bg-card"
              onClick={() => ask.mutate(example)}
            >
              {example}
            </Button>
          ))}
        </div>
      )}
    </div>
  )
}
