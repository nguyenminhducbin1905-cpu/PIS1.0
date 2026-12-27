import type { Answer, Choice } from "@/features/assistant/assistant-api"
import { ApiError } from "@/lib/api/errors"

/** Ham thuan cua o Them nhanh. Doc ngay gio trong cau la viec cua may chu (SRS TG9), o day khong doc lai lan nua. */

export type AddKind = "task" | "event"

const OPENING: Record<AddKind, string> = {
  task: "thêm việc",
  event: "thêm lịch",
}

/**
 * "thêm việc ...", "tạo giúp tôi một lịch ...": cau da tu noi ro them gi thi gui nguyen van. Cung dang cau voi mau ADD cua
 * ChangeRequest o may chu, de "ghi âm buổi phỏng vấn" hay "đặt vé tàu" van la ten viec.
 */
const SAYS_WHAT =
  /^(?:thêm|tạo|đặt|ghi|lên)(?: (?:vào|thêm))?(?: (?:cho|giúp|hộ|giùm)(?: (?:tôi|mình|tớ|tui|em))?)?(?: (?:một|1|cái))? (?:((?:công |đầu )?việc|task)|lịch|sự kiện|(?:cuộc|buổi)(?= (?:hẹn|họp|học|gặp)))(?=[\s:,]|$)/i

/** "thêm họp nhóm 15h thứ Ba vào lịch": noi them gi o cuoi cau (mau INTO_CALENDAR cua ChangeRequest). */
const INTO_CALENDAR = /^(?:thêm|ghi) .+ vào lịch(?=[\s:,]|$)/i

/** Cau gui len may chu, va no them viec hay them lich. */
export function addRequest(
  kind: AddKind,
  text: string
): { kind: AddKind; message: string } {
  const message = text.trim()
  const said = message.normalize("NFC")
  const own = SAYS_WHAT.exec(said)
  if (own) {
    return { kind: own[1] ? "task" : "event", message }
  }
  return INTO_CALENDAR.test(said)
    ? { kind: "event", message }
    : { kind, message: `${OPENING[kind]} ${message}` }
}

export type AddReply =
  | { type: "draft"; text: string; choices: Choice[] }
  /** PIS hoi lai cho con thieu, hoac noi vi sao chua ghi duoc. */
  | { type: "ask"; text: string }
  /** Cau ket thuc nhu mot cau hoi nen PIS da mang di hoi AI. */
  | { type: "question" }

export function readReply(answers: Answer[]): AddReply {
  const [answer] = answers
  if (answer?.choices) {
    return { type: "draft", text: answer.text, choices: answer.choices }
  }
  return answer === undefined || answer.fn !== undefined
    ? { type: "question" }
    : { type: "ask", text: answer.text }
}

/** Loi AI_OFFLINE, AI_TIMEOUT, AI_FAILED chi co khi cau da bi doc thanh cau hoi: them viec thi khong can AI. */
export function readAsQuestion(error: Error): boolean {
  return error instanceof ApiError && (error.code?.startsWith("AI_") ?? false)
}

/** Bam Luu ma ban nhap da qua 15 phut thi may chu van tra 200, chi khac o cau tra loi (ChangeDrafts.press). */
export function isSaved(answer: Answer): boolean {
  return answer.text.startsWith("Đã lưu")
}
