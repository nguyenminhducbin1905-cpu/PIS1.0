import { Outlet } from "react-router"
import { useQueryClient } from "@tanstack/react-query"

import { Button } from "@/components/ui/button"
import { clearToken } from "@/lib/auth/token-store"

/** Khung chung cho cac trang can dang nhap: header co nut Dang xuat. */
export function AppLayout() {
  const queryClient = useQueryClient()

  function handleLogout() {
    queryClient.clear()
    clearToken()
  }

  return (
    <div className="min-h-svh">
      <header className="border-b">
        <div className="mx-auto flex h-12 max-w-3xl items-center justify-between px-4">
          <span className="font-medium">PIS</span>
          <Button variant="ghost" size="sm" onClick={handleLogout}>
            Đăng xuất
          </Button>
        </div>
      </header>
      <main className="mx-auto max-w-3xl p-4">
        <Outlet />
      </main>
    </div>
  )
}
