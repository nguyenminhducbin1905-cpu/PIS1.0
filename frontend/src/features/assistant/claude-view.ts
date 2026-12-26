import type { ClaudePreviewInput, ClaudeRequest } from "./claude-api"

/** Nut Hoi Claude duoi mot cau tra loi dua cau hoi va Project sang form. */
export type ClaudeStart = { question: string; projectId?: number }

/**
 * Moi thu mac dinh la dong. Rieng Project ma cau tra loi vua noi toi thi viec chua xong cua no duoc tich san; chu van
 * con phai xem truoc roi moi gui.
 */
export function startingInput(start: ClaudeStart | null): ClaudePreviewInput {
  return {
    question: start?.question ?? "",
    projectId: start?.projectId,
    openTasks: start?.projectId !== undefined,
    finishedTasks: false,
    calendar: false,
    taskDescriptions: false,
    rescheduleReasons: false,
    eventDetails: false,
    memoryIds: [],
  }
}

function indentOf(line: string): number {
  return line.length - line.trimStart().length
}

/**
 * Tich hay bo tich mot dong cua ban xem truoc. Cac dong thut vao ngay duoi no (viec con, mo ta, ly do doi han) di theo:
 * bo mot viec ma con sot mo ta cua no thi van lo dieu dinh giau.
 */
export function toggleLine(
  lines: string[],
  removed: ReadonlySet<number>,
  index: number
): Set<number> {
  const next = new Set(removed)
  const remove = !removed.has(index)
  let line = index
  do {
    if (remove) {
      next.add(line)
    } else {
      next.delete(line)
    }
    line++
  } while (
    line < lines.length &&
    indentOf(lines[line]) > indentOf(lines[index])
  )
  return next
}

const FAILURES: Record<NonNullable<ClaudeRequest["failure"]>, string> = {
  KEY: "Worker chưa có khóa Claude, hoặc Claude không nhận khóa đó. Cậu sửa worker.env rồi chạy docker compose up -d worker.",
  REJECTED:
    "Claude từ chối lần gửi này. Nếu là hết tiền nạp hay chạm hạn mức tháng thì cậu xem ở Claude Console.",
  BUSY: "Claude đang quá tải. Cậu thử lại sau ít phút.",
  OFFLINE:
    "Worker không nối được tới Claude nên chưa gửi gì. Cậu kiểm tra mạng của máy chủ.",
  TIMEOUT:
    "Quá 3 phút chưa xong nên tôi đã dừng. Claude có thể vẫn tính tiền lần này.",
  EMPTY:
    "Claude dùng hết số token cho phép mà chưa viết được câu trả lời. Cậu chia câu hỏi nhỏ hơn rồi thử lại.",
  WORKER_OFF: "Worker AI đang tắt nên chưa gửi gì.",
  LOST: "Mất liên lạc giữa chừng, không rõ Claude đã tính tiền chưa. Cậu xem ở Claude Console trước khi gửi lại.",
}

/** Vi sao khong co cau tra loi, kem loi nguyen van cua Claude neu co. */
export function failureText(request: ClaudeRequest): string {
  const reason = FAILURES[request.failure ?? "LOST"]
  return request.failureDetail
    ? `${reason} Claude ghi: "${request.failureDetail}"`
    : reason
}

/** Ma loi khi xem truoc hoac gui (ConflictCode). */
export const CLAUDE_ERRORS_BY_CODE: Record<string, string> = {
  CLAUDE_DISABLED: "Nút Hỏi Claude đang tắt trên máy chủ này.",
  CLAUDE_PREVIEW_EXPIRED:
    "Bản xem trước đã để quá 15 phút, dữ liệu có thể đã đổi. Cậu bấm Hủy rồi xem lại bản mới.",
  CLAUDE_DAILY_LIMIT: "Hôm nay đã hết lượt hỏi Claude. Mai cậu hỏi tiếp.",
}

export const CLAUDE_ERRORS_BY_STATUS: Record<number, string> = {
  400: "Câu hỏi không được để trống và dài tối đa 2.000 ký tự.",
  404: "Bản xem trước này không còn. Cậu bấm Hủy rồi xem lại bản mới.",
}

export function formatCount(value: number): string {
  return value.toLocaleString("vi-VN")
}

export function formatUsd(value: number): string {
  return `${value.toLocaleString("vi-VN", { maximumFractionDigits: 3 })} USD`
}

/** "claude-sonnet-5-6, 2.104 token vào, 1.873 token ra, 0,023 USD"; rong khi Claude chua dung toi token nao. */
export function costText(request: ClaudeRequest): string | null {
  if (request.usd === undefined) {
    return null
  }
  return [
    request.model,
    `${formatCount(request.tokensIn ?? 0)} token vào`,
    `${formatCount(request.tokensOut ?? 0)} token ra`,
    formatUsd(request.usd),
  ].join(", ")
}
