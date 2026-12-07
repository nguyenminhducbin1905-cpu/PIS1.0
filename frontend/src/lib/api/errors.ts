export class ApiError extends Error {
  // Khong dung parameter property vi tsconfig bat erasableSyntaxOnly.
  status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = "ApiError"
    this.status = status
  }
}

/**
 * Doi loi goi API thanh cau thong bao cho nguoi dung.
 * byStatus: thong bao rieng cho tung ma trang thai cua tinh nang.
 */
export function describeApiError(
  error: unknown,
  byStatus: Record<number, string> = {}
): string {
  if (error instanceof ApiError) {
    return byStatus[error.status] ?? "Máy chủ gặp lỗi, vui lòng thử lại."
  }
  return "Không kết nối được máy chủ."
}
