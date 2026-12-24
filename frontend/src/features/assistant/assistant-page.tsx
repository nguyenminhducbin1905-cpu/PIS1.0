import { useEffect, useRef, useState, type FormEvent } from "react"
import { Link } from "react-router"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { describeApiError } from "@/lib/api/errors"
import {
  useAsk,
  useConversation,
  type Answer,
  type Exchange,
} from "./assistant-api"
import {
  answerLines,
  ASK_ERRORS_BY_CODE,
  pageLink,
  type AnswerLine,
} from "./assistant-view"

const EXAMPLES = [
  "Hôm nay còn việc gì?",
  "Việc nào đang trễ?",
  "Tuần sau có lịch gì?",
  "7 ngày qua xong được mấy việc?",
]

/** Muc cua danh sach thut dau dong, de dong dai xuong hang van thang voi chu. */
const LINE_CLASS: Record<AnswerLine["kind"], string> = {
  heading: "font-medium",
  text: "",
  item: "pl-4 before:-ml-4 before:inline-block before:w-4 before:content-['•']",
  detail: "pl-8 text-muted-foreground",
  gap: "h-2",
}

/** Mot phan cua cau tra loi (SRS H4): "Tôi hiểu" noi ro da xem gi, roi so lieu, roi link toi trang tuong ung. */
function AnswerPart({ answer }: { answer: Answer }) {
  const link = pageLink(answer)
  return (
    <section className="flex flex-col gap-2 py-3 first:pt-0 last:pb-0">
      {answer.understood && (
        <p className="text-xs text-muted-foreground">
          Tôi hiểu: {answer.understood}
        </p>
      )}
      <div className="flex flex-col gap-0.5 text-sm">
        {answerLines(answer.text).map((line, index) => (
          <p key={index} className={LINE_CLASS[line.kind]}>
            {line.text}
          </p>
        ))}
      </div>
      {link && (
        <Link
          to={link.to}
          className="self-start text-sm font-medium text-brand-700 hover:underline"
        >
          {link.label}
        </Link>
      )}
    </section>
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
      <Card>
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(exchange.error, {}, ASK_ERRORS_BY_CODE)}
        </p>
      </Card>
    )
  }
  return (
    <Card className="flex flex-col divide-y">
      {exchange.data?.answers.map((answer, index) => (
        <AnswerPart key={index} answer={answer} />
      ))}
    </Card>
  )
}

/**
 * Trang Tro ly: hoi bang cau binh thuong, may chu tra loi bang so lieu that (SRS H1 den H4). Trang chi hien, khong tu
 * tinh hay doan gi.
 */
export function AssistantPage() {
  const ask = useAsk()
  const conversation = useConversation()
  const [question, setQuestion] = useState("")
  const newestRef = useRef<HTMLLIElement>(null)

  const newest = conversation.at(-1)
  const waiting = newest?.status === "pending"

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

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold tracking-tight">Trợ lý</h1>

      {conversation.length === 0 ? (
        <Card className="flex flex-col gap-3 text-sm">
          <p>
            Hỏi về việc, lịch và số liệu bằng câu bình thường, có dấu hay không
            dấu đều được.
          </p>
          <div className="flex flex-wrap gap-2">
            {EXAMPLES.map((example) => (
              <Button
                key={example}
                variant="outline"
                onClick={() => ask.mutate(example)}
              >
                {example}
              </Button>
            ))}
          </div>
          <p className="text-muted-foreground">
            AI chạy trên máy bàn ở nhà: câu hỏi không gửi ra ngoài và không được
            lưu lại. Lúc AI nghỉ, các lệnh /homnay, /tre, /tuan vẫn dùng được.
          </p>
        </Card>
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
              <p className="max-w-[85%] self-end rounded-2xl bg-accent px-4 py-2 text-sm text-accent-foreground">
                {exchange.variables}
              </p>
              <Reply exchange={exchange} />
            </li>
          ))}
        </ol>
      )}

      <form
        onSubmit={handleSubmit}
        className="sticky bottom-0 -mx-4 flex gap-2 bg-background px-4 pt-2 pb-4"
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
        <Button type="submit" disabled={waiting || question.trim() === ""}>
          Hỏi
        </Button>
      </form>
    </div>
  )
}
