import { stripMarks } from "@/lib/strip-marks"
import type { Answer, Source } from "./assistant-api"

export type AnswerLine = {
  kind: "heading" | "text" | "item" | "detail" | "gap"
  text: string
}

/** Cach may chu danh dau dong (AnswerResponse): mot muc cua danh sach, va dong thuoc muc ngay tren no. */
const ITEM = "• "
const DETAIL = "   "

/** Tach cau tra loi thanh dong de can le. Dong nam ngay tren mot danh sach la tieu de cua danh sach do. */
export function answerLines(text: string): AnswerLine[] {
  const lines = text.split("\n")
  return lines.map((line, index) => {
    if (line === "") {
      return { kind: "gap", text: "" }
    }
    if (line.startsWith(ITEM)) {
      return { kind: "item", text: line.slice(ITEM.length) }
    }
    if (line.startsWith(DETAIL)) {
      return { kind: "detail", text: line.trim() }
    }
    const titled = lines[index + 1]?.startsWith(ITEM)
    return { kind: titled ? "heading" : "text", text: line }
  })
}

/** Trang co cung so lieu voi cau tra loi, de xem day du hoac thao tac. Khong co trang nao thi null. */
export function pageLink(answer: Answer): { to: string; label: string } | null {
  switch (answer.fn) {
    case "TODAY":
      return { to: "/", label: "Mở trang Hôm nay" }
    case "STATS":
      return { to: "/dashboard", label: "Mở trang Thống kê" }
    case "AGENDA":
      return { to: "/calendar", label: "Mở trang Lịch" }
    case "TASKS":
      return {
        to:
          answer.projectId === undefined
            ? "/tasks"
            : `/tasks?project=${answer.projectId}`,
        label: "Mở trang Task",
      }
    default:
      return null
  }
}

/** Moi loai nguon goi la gi va xem o trang nao. */
export const SOURCE_PAGES: Record<
  Source["kind"],
  { to: string; label: string }
> = {
  MEMORY: { to: "/assistant?view=memory", label: "Memory" },
  TASK: { to: "/tasks", label: "Task" },
  EVENT: { to: "/calendar", label: "Lịch" },
}

/** Loc danh sach Memory: moi chu dang go deu co trong noi dung, khong phan biet dau va thu tu. */
export function matchesSearch(content: string, search: string): boolean {
  const plain = stripMarks(content)
  return stripMarks(search)
    .split(/\s+/)
    .every((word) => plain.includes(word))
}

/** Ma loi cua POST /api/ai/chat (SRS H7). Cung giong noi voi cac cau tra loi khac (QG1). */
export const ASK_ERRORS_BY_CODE: Record<string, string> = {
  AI_OFFLINE:
    "AI đang nghỉ, thưa cậu. Thường là vì máy bàn đang tắt, hoặc card đồ họa đang nhường cho game. Các lệnh /homnay, /tre, /tuan vẫn dùng được.",
  AI_TIMEOUT:
    "AI trả lời lâu quá nên tôi đã dừng. Cậu thử lại sau ít phút, hoặc dùng các lệnh /homnay, /tre, /tuan.",
  AI_FAILED:
    "AI gặp lỗi khi đọc câu này. Cậu thử hỏi lại; vẫn lỗi thì xem log của worker.",
}
