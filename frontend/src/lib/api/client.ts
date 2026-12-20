import { fileNameFromDisposition } from "@/lib/api/content-disposition"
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

/** Goi API kem token; 401 thi xoa token; loi thi nem ApiError. Dung chung cho JSON va tai file. */
async function send(
  method: string,
  path: string,
  body?: unknown
): Promise<Response> {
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
  return response
}

async function request<T>(
  method: string,
  path: string,
  body?: unknown
): Promise<T> {
  const response = await send(method, path, body)
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

/**
 * Tai file bang fetch kem token (link thuong khong gui duoc header Authorization). Tra noi dung va ten file theo
 * Content-Disposition cua may chu, khong co thi null.
 */
async function download(
  path: string
): Promise<{ blob: Blob; fileName: string | null }> {
  const response = await send("GET", path)
  return {
    blob: await response.blob(),
    fileName: fileNameFromDisposition(
      response.headers.get("Content-Disposition")
    ),
  }
}

export const api = {
  get: <T>(path: string) => request<T>("GET", path),
  post: <T>(path: string, body?: unknown) => request<T>("POST", path, body),
  put: <T>(path: string, body: unknown) => request<T>("PUT", path, body),
  delete: (path: string) => request<void>("DELETE", path),
  download,
}
