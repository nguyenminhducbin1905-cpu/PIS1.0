import { useEffect, useRef } from "react"
import { NavLink, Outlet, useLocation } from "react-router"
import { useQueryClient } from "@tanstack/react-query"

import { Button } from "@/components/ui/button"
import { InstancePill } from "@/features/instance/instance-pill"
import { ReminderBanner } from "@/features/reminder/reminder-banner"
import { clearToken } from "@/lib/auth/token-store"
import { cn } from "@/lib/utils"

/** Thu tu theo tan suat dung: viec hang ngay truoc, quan tri sau. */
const NAV_LINKS = [
  { to: "/", label: "Hôm nay" },
  { to: "/assistant", label: "Trợ lý" },
  { to: "/tasks", label: "Task" },
  { to: "/calendar", label: "Lịch" },
  { to: "/dashboard", label: "Thống kê" },
  { to: "/goals", label: "Goal" },
  { to: "/projects", label: "Project" },
  { to: "/tags", label: "Tag" },
  { to: "/data", label: "Dữ liệu" },
]

/** Trang nhieu cot (luoi Bento, lich thang, bieu do) dung khung rong; trang danh sach/form giu khung hep de de doc. */
const WIDE_PATHS = new Set(["/", "/tasks", "/calendar", "/dashboard"])

function pageWidthClass(pathname: string) {
  return WIDE_PATHS.has(pathname) ? "max-w-6xl" : "max-w-3xl"
}

/** Khung chung cho cac trang can dang nhap: ten moi truong (SRS D7), dieu huong, nut Dang xuat va banner nhac viec (R12). */
export function AppLayout() {
  const queryClient = useQueryClient()
  const { pathname } = useLocation()
  const navRef = useRef<HTMLElement>(null)

  // Tren dien thoai thanh tab cuon ngang: dua tab dang chon vao vung nhin thay moi khi doi trang.
  useEffect(() => {
    const active = navRef.current?.querySelector<HTMLElement>(
      '[aria-current="page"]'
    )
    active?.scrollIntoView?.({ block: "nearest", inline: "center" })
  }, [pathname])

  function handleLogout() {
    queryClient.clear()
    clearToken()
  }

  return (
    <div className="min-h-svh">
      <header className="bg-linear-to-r from-brand-950 to-brand-700 text-white">
        {/* Luon rong nhu nhau o moi trang: du cho cho ca chin tab, va tab khong nhay cho khi doi trang. */}
        <div className="mx-auto flex max-w-6xl flex-col gap-3 px-4 pt-4 pb-3 sm:flex-row sm:items-center sm:gap-6">
          <div className="flex items-center justify-between gap-3">
            <span className="flex items-center gap-2 text-lg font-semibold tracking-tight">
              <span
                aria-hidden
                className="inline-block size-2.5 rounded-full bg-brand-300"
              />
              PIS
              <InstancePill />
            </span>
            <Button
              variant="ghost"
              size="sm"
              className="text-white hover:bg-white/15 hover:text-white sm:hidden"
              onClick={handleLogout}
            >
              Đăng xuất
            </Button>
          </div>
          <nav
            ref={navRef}
            aria-label="Điều hướng chính"
            className="-mx-4 flex min-w-0 flex-1 [scrollbar-width:none] gap-1 overflow-x-auto px-4 sm:mx-0 sm:px-0 [&::-webkit-scrollbar]:hidden"
          >
            {NAV_LINKS.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                end={link.to === "/"}
                className={({ isActive }) =>
                  cn(
                    "shrink-0 rounded-full px-3.5 py-1.5 text-sm whitespace-nowrap transition-colors",
                    isActive
                      ? "bg-brand-300 font-semibold text-brand-950"
                      : "text-white hover:bg-white/15"
                  )
                }
              >
                {link.label}
              </NavLink>
            ))}
          </nav>
          <Button
            variant="ghost"
            size="sm"
            className="hidden text-white hover:bg-white/15 hover:text-white sm:inline-flex"
            onClick={handleLogout}
          >
            Đăng xuất
          </Button>
        </div>
      </header>
      <main className={cn("mx-auto p-4 sm:py-6", pageWidthClass(pathname))}>
        <ReminderBanner />
        <Outlet />
      </main>
    </div>
  )
}
