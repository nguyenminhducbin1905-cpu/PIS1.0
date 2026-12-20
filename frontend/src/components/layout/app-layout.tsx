import { NavLink, Outlet } from "react-router"
import { useQueryClient } from "@tanstack/react-query"

import { Button } from "@/components/ui/button"
import { ReminderBanner } from "@/features/reminder/reminder-banner"
import { clearToken } from "@/lib/auth/token-store"
import { cn } from "@/lib/utils"

const NAV_LINKS = [
  { to: "/", label: "Hôm nay" },
  { to: "/goals", label: "Goal" },
  { to: "/projects", label: "Project" },
  { to: "/tasks", label: "Task" },
  { to: "/calendar", label: "Lịch" },
  { to: "/dashboard", label: "Thống kê" },
  { to: "/tags", label: "Tag" },
  { to: "/data", label: "Dữ liệu" },
]

/** Khung chung cho cac trang can dang nhap: dieu huong, nut Dang xuat va banner nhac viec (SRS R12). */
export function AppLayout() {
  const queryClient = useQueryClient()

  function handleLogout() {
    queryClient.clear()
    clearToken()
  }

  return (
    <div className="min-h-svh">
      <header className="border-b">
        <div className="mx-auto flex min-h-12 max-w-3xl flex-wrap items-center justify-between gap-2 px-4 py-2">
          <div className="flex flex-wrap items-center gap-3">
            <span className="font-medium">PIS</span>
            <nav className="flex flex-wrap items-center gap-1">
              {NAV_LINKS.map((link) => (
                <NavLink
                  key={link.to}
                  to={link.to}
                  end={link.to === "/"}
                  className={({ isActive }) =>
                    cn(
                      "rounded-lg px-2.5 py-1 text-sm transition-colors",
                      isActive
                        ? "bg-muted font-medium"
                        : "text-muted-foreground hover:text-foreground"
                    )
                  }
                >
                  {link.label}
                </NavLink>
              ))}
            </nav>
          </div>
          <Button variant="ghost" size="sm" onClick={handleLogout}>
            Đăng xuất
          </Button>
        </div>
      </header>
      <main className="mx-auto max-w-3xl p-4">
        <ReminderBanner />
        <Outlet />
      </main>
    </div>
  )
}
