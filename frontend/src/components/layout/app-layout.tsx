import type { ComponentType } from "react"
import { Link, NavLink, Outlet } from "react-router"
import { useQueryClient } from "@tanstack/react-query"
import {
  CalendarDays,
  ChartColumn,
  ChevronDown,
  Database,
  ListTodo,
  LogOut,
  MessageCircle,
  Sun,
  Tag,
  Target,
} from "lucide-react"

import { Button } from "@/components/ui/button"
import {
  Menu,
  MenuItem,
  MenuLink,
  MenuSeparator,
  MoreMenuRoot,
} from "@/components/ui/menu"
import { InstancePill } from "@/features/instance/instance-pill"
import { ReminderBanner } from "@/features/reminder/reminder-banner"
import { offerUndo } from "@/features/task/undo"
import { UndoToast } from "@/features/task/undo-toast"
import { clearToken } from "@/lib/auth/token-store"
import { cn } from "@/lib/utils"
import { Shortcuts } from "./shortcuts"

type PageLink = {
  to: string
  label: string
  icon: ComponentType<{ className?: string }>
}

/** Nam muc dung hang ngay. Project nam trong Goal. */
const MAIN_LINKS: PageLink[] = [
  { to: "/", label: "Hôm nay", icon: Sun },
  { to: "/tasks", label: "Task", icon: ListTodo },
  { to: "/calendar", label: "Lịch", icon: CalendarDays },
  { to: "/goals", label: "Goal", icon: Target },
  { to: "/assistant", label: "Trợ lý", icon: MessageCircle },
]

/** Thinh thoang moi mo: cuoi thanh ben tren may tinh, menu "Khác" tren dien thoai. */
const MORE_LINKS: PageLink[] = [
  { to: "/dashboard", label: "Thống kê", icon: ChartColumn },
  { to: "/tags", label: "Tag", icon: Tag },
  { to: "/data", label: "Dữ liệu", icon: Database },
]

const SIDE_ITEM =
  "flex h-9 items-center gap-2.5 rounded-lg px-2.5 text-sm outline-none focus-visible:ring-3 focus-visible:ring-ring/50"

function Brand() {
  return (
    <span className="flex items-center gap-2 text-lg font-semibold tracking-tight">
      <span
        aria-hidden
        className="inline-block size-2.5 rounded-full bg-brand-700"
      />
      PIS
      <InstancePill />
    </span>
  )
}

function SideLinks({ links }: { links: PageLink[] }) {
  return links.map(({ to, label, icon: Icon }) => (
    <NavLink
      key={to}
      to={to}
      end={to === "/"}
      className={({ isActive }) =>
        cn(
          SIDE_ITEM,
          isActive
            ? "bg-sidebar-accent font-semibold text-sidebar-accent-foreground shadow-[0_1px_2px_rgb(0_0_0/0.05)] [&_svg]:text-brand-700"
            : "text-sidebar-foreground hover:bg-sidebar-accent/60"
        )
      }
    >
      <Icon className="size-4 shrink-0" />
      {label}
    </NavLink>
  ))
}

/** Thanh duoi cua dien thoai: nam muc chinh, trong tam ngon cai. */
function BottomTabs() {
  return (
    <nav
      aria-label="Điều hướng chính"
      className="fixed inset-x-0 bottom-0 z-10 flex h-(--tabbar) border-t bg-sidebar pr-[env(safe-area-inset-right)] pb-[env(safe-area-inset-bottom)] pl-[env(safe-area-inset-left)] lg:hidden"
    >
      {MAIN_LINKS.map(({ to, label, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          end={to === "/"}
          className={({ isActive }) =>
            cn(
              "flex min-w-0 flex-1 flex-col items-center justify-center gap-0.5 text-[11px] outline-none focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:ring-inset",
              isActive
                ? "font-semibold text-brand-700"
                : "text-sidebar-foreground"
            )
          }
        >
          <Icon className="size-5" />
          {label}
        </NavLink>
      ))}
    </nav>
  )
}

/**
 * Khung chung cho cac trang can dang nhap: ten moi truong (SRS D7), dieu huong, nut Dang xuat, banner nhac viec (R12) va
 * loi moi Hoan tac. May tinh: thanh ben mau diu o ben trai. Dien thoai: thanh duoi. Moi trang dung chung mot do rong,
 * nen doi trang thi noi dung khong nhay cho.
 */
export function AppLayout() {
  const queryClient = useQueryClient()

  function handleLogout() {
    queryClient.clear()
    offerUndo(null)
    clearToken()
  }

  return (
    <div className="min-h-svh pt-[env(safe-area-inset-top)] pr-[env(safe-area-inset-right)] pl-[env(safe-area-inset-left)] [--tabbar:calc(3.5rem+env(safe-area-inset-bottom))] lg:grid lg:grid-cols-[13.5rem_minmax(0,1fr)] lg:[--tabbar:0px]">
      <aside className="sticky top-0 hidden h-svh flex-col gap-6 overflow-y-auto bg-sidebar px-3 pt-6 pb-4 lg:flex">
        <div className="px-2.5">
          <Brand />
        </div>
        <nav aria-label="Điều hướng chính" className="flex flex-col gap-1">
          <SideLinks links={MAIN_LINKS} />
        </nav>
        <div className="mt-auto flex flex-col gap-1">
          <nav aria-label="Trang khác" className="flex flex-col gap-1">
            <SideLinks links={MORE_LINKS} />
          </nav>
          <Shortcuts />
          <button
            type="button"
            className={cn(
              SIDE_ITEM,
              "cursor-pointer text-sidebar-foreground hover:bg-sidebar-accent/60"
            )}
            onClick={handleLogout}
          >
            <LogOut className="size-4 shrink-0" />
            Đăng xuất
          </button>
        </div>
      </aside>

      <div className="min-w-0">
        <header className="flex items-center justify-between px-4 pt-3 lg:hidden">
          <Brand />
          <Menu
            trigger={
              <Button variant="ghost" size="sm">
                Khác
                <ChevronDown />
              </Button>
            }
          >
            {MORE_LINKS.map(({ to, label }) => (
              <MenuLink key={to} render={<Link to={to} />}>
                {label}
              </MenuLink>
            ))}
            <MenuSeparator />
            <MenuItem onClick={handleLogout}>Đăng xuất</MenuItem>
          </Menu>
        </header>
        <main className="mx-auto max-w-5xl px-4 pt-3 pb-[calc(var(--tabbar)+1.5rem)] lg:px-8 lg:pt-7">
          <ReminderBanner />
          <Outlet />
        </main>
      </div>

      <UndoToast />
      <BottomTabs />
      <MoreMenuRoot />
    </div>
  )
}
