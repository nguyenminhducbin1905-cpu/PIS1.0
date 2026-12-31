import { Card } from "@/components/ui/card"
import { Segmented } from "@/components/ui/segmented"
import { describeApiError } from "@/lib/api/errors"
import {
  useAnswerSuggestion,
  useSuggestions,
  type SuggestionAnswer,
} from "./suggestion-api"

const ANSWERS: { value: SuggestionAnswer; label: string }[] = [
  { value: "USEFUL", label: "Đáng nói" },
  { value: "DISMISSED", label: "Bỏ qua" },
]

const ANSWER_ERRORS = {
  404: "Đề xuất này không còn nữa.",
  409: "Đề xuất này của ngày trước, đã hết hiệu lực.",
}

/**
 * Khung "PIS định nhắc" cua dot im lang (SRS P7): moi dong mot cau va hai nut cham diem, bam nham thi bam nut kia. Khong
 * co de xuat, hoac dang tat, thi khong hien khung.
 */
export function SuggestionCard({ className }: { className?: string }) {
  const { data } = useSuggestions()
  const answer = useAnswerSuggestion()

  if (!data || data.length === 0) {
    return null
  }

  return (
    <Card className={className}>
      <h2 className="text-sm font-semibold">PIS định nhắc</h2>
      <p className="text-xs text-muted-foreground">
        Đang chạy thử: bấm để chấm, không đổi việc hay lịch nào.
      </p>
      <ul className="mt-2 flex flex-col divide-y">
        {data.map((item) => (
          <li
            key={item.id}
            className="flex flex-wrap items-center gap-x-3 gap-y-2 py-2.5 last:pb-0"
          >
            <p className="min-w-0 flex-1 basis-64 text-sm wrap-anywhere">
              {item.message}
            </p>
            <Segmented
              label={`Chấm: ${item.message}`}
              options={ANSWERS}
              value={item.answer}
              onChange={(value) =>
                answer.mutate({ id: item.id, answer: value })
              }
            />
          </li>
        ))}
      </ul>
      {answer.isError && (
        <p role="alert" className="mt-2 text-sm text-destructive">
          {describeApiError(answer.error, ANSWER_ERRORS)}
        </p>
      )}
    </Card>
  )
}
