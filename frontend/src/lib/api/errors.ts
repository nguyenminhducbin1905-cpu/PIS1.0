export class ApiError extends Error {
  // Khong dung parameter property vi tsconfig bat erasableSyntaxOnly.
  status: number
  /** Ma loi nghiep vu cua backend (vi du BLOCK_CYCLE) khi co; xem ConflictCode o backend. */
  code?: string

  constructor(status: number, message: string, code?: string) {
    super(message)
    this.name = "ApiError"
    this.status = status
    this.code = code
  }
}

/**
 * Doi loi goi API thanh cau thong bao cho nguoi dung.
 * byCode: thong bao cho tung ma loi nghiep vu (uu tien cao nhat, chinh xac nhat).
 * byStatus: thong bao chung cho tung ma trang thai cua tinh nang (phuong an du phong).
 */
export function describeApiError(
  error: unknown,
  byStatus: Record<number, string> = {},
  byCode: Record<string, string> = {}
): string {
  if (error instanceof ApiError) {
    if (error.code !== undefined && error.code in byCode) {
      return byCode[error.code]
    }
    return byStatus[error.status] ?? "Máy chủ gặp lỗi, vui lòng thử lại."
  }
  return "Không kết nối được máy chủ."
}
