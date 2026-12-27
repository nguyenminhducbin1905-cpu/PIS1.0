import { answerLines, type AnswerLine } from "./assistant-view"

/** Muc cua danh sach thut dau dong, de dong dai xuong hang van thang voi chu. */
const LINE_CLASS: Record<AnswerLine["kind"], string> = {
  heading: "font-medium",
  text: "",
  item: "pl-4 before:-ml-4 before:inline-block before:w-4 before:content-['•']",
  detail: "pl-8 text-muted-foreground",
  gap: "h-2",
}

/** Chu cua may chu theo dung cach danh dau dong cua AnswerResponse: cau tra loi cua Tro ly va ban nhap o Them nhanh. */
export function AnswerText({ text }: { text: string }) {
  return (
    <div className="flex flex-col gap-0.5 text-sm">
      {answerLines(text).map((line, index) => (
        <p key={index} className={LINE_CLASS[line.kind]}>
          {line.text}
        </p>
      ))}
    </div>
  )
}
