import { useSyncExternalStore } from "react"

// Khoa rieng cho JWT, khac voi khoa "theme" cua ThemeProvider.
const TOKEN_KEY = "pis.accessToken"

const listeners = new Set<() => void>()

function notify() {
  listeners.forEach((listener) => listener())
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
  notify()
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
  notify()
}

function subscribe(listener: () => void) {
  listeners.add(listener)

  // Tab khac dang nhap hoac dang xuat thi tab nay cung cap nhat theo.
  const handleStorage = (event: StorageEvent) => {
    if (event.storageArea !== localStorage) {
      return
    }
    if (event.key === TOKEN_KEY || event.key === null) {
      listener()
    }
  }
  window.addEventListener("storage", handleStorage)

  return () => {
    listeners.delete(listener)
    window.removeEventListener("storage", handleStorage)
  }
}

/** true khi dang giu token; doi gia tri la giao dien tu ve lai. */
export function useIsAuthenticated() {
  return useSyncExternalStore(subscribe, () => getToken() !== null)
}
