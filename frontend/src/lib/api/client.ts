import { ApiError } from "@/lib/api/errors"
import { clearToken, getToken } from "@/lib/auth/token-store"

/** Lay ma loi nghiep vu (truong "code") tu than loi JSON neu co; khong co hoac khong phai JSON thi undefined. */
async function readErrorCode(response: Response): Promise<string | undefined> {
  try {
    const body: unknown = await response.json()
    if (
      typeof body === "object" &&
      body !== null &&
      "code" in body &&
      typeof body.code === "string"
    ) {
      return body.code
    }
  } catch {
    // Than loi rong hoac khong phai JSON (vi du 401 cua Spring Security): khong co ma.
  }
  return undefined
}

async function request<T>(
  method: string,
  path: string,
  body?: unknown
): Promise<T> {
  const headers: Record<string, string> = {}

  // path luon la /api/... cung dia chi voi trang web nen token chi gui noi bo.
  const token = getToken()
  if (token !== null) {
    headers.Authorization = `Bearer ${token}`
  }
  if (body !== undefined) {
    headers["Content-Type"] = "application/json"
  }

  const response = await fetch(path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })

  if (response.status === 401) {
    // The het han hoac khong hop le: xoa token, RequireAuth se dua ve /login.
    clearToken()
  }
  if (!response.ok) {
    throw new ApiError(
      response.status,
      response.statusText,
      await readErrorCode(response)
    )
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

export const api = {
  get: <T>(path: string) => request<T>("GET", path),
  post: <T>(path: string, body?: unknown) => request<T>("POST", path, body),
  put: <T>(path: string, body: unknown) => request<T>("PUT", path, body),
  delete: (path: string) => request<void>("DELETE", path),
}
