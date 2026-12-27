import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

/**
 * Khung cua mot dong viec, mot kieu cho trang Hom nay, Lich va Task: o tron ben trai, ten kem chu phu, nhan va han ben
 * phai, menu "⋯" cuoi dong. May tinh thuong vua mot dong; dien thoai thi nhan va han xuong dong duoi. Phan mo rong
 * (chi tiet, subtask, form) nam ben duoi, thang voi ten.
 */
export function TaskRow({
  lead,
  title,
  closed = false,
  crossedOut = false,
  meta,
  badges,
  due,
  overdue = false,
  actions,
  children,
}: {
  /** DoneCircle, hoac nut mo cua task cha. */
  lead: ReactNode
  /** Ten viec, hoac nut mang ten viec khi dong mo rong duoc. */
  title: ReactNode
  /** Viec da dong: mau diu di. */
  closed?: boolean
  /** Da huy: gach ngang. */
  crossedOut?: boolean
  /** Chu phu ngay sau ten: Project, task cha, dang lam bao nhieu phan tram. */
  meta?: ReactNode
  badges?: ReactNode
  /** "Hạn hôm nay 23:59"; overdue thi doi thanh "Quá hạn hôm nay 23:59". */
  due?: string | null
  overdue?: boolean
  actions?: ReactNode
  children?: ReactNode
}) {
  return (
    <div className="flex flex-col">
      <div
        className={cn(
          "flex items-start gap-1 rounded-lg hover:bg-muted/50 has-focus-visible:bg-muted/50",
          !actions && "pr-2"
        )}
      >
        {lead}
        <div className="flex min-w-0 flex-1 flex-wrap items-center gap-x-3 gap-y-0.5 py-1.5 wrap-anywhere pointer-coarse:py-2.5">
          <div
            className={cn(
              "flex min-w-[min(100%,14rem)] flex-1 flex-wrap items-baseline gap-x-2 text-[15px] leading-5 font-medium",
              closed && "text-muted-foreground",
              crossedOut && "line-through"
            )}
          >
            {title}
            {meta && (
              <span className="flex min-w-0 flex-wrap items-center gap-x-2 text-xs leading-5 font-normal text-muted-foreground empty:hidden">
                {meta}
              </span>
            )}
          </div>
          {/* Nhan va han di chung: het cho thi ca hai cung xuong dong, khong tach moi thu mot noi. */}
          <div className="flex min-w-0 flex-wrap items-center gap-x-2 gap-y-0.5 empty:hidden">
            {badges}
            {due && (
              <span
                className={cn(
                  "text-xs leading-5 whitespace-nowrap tabular-nums",
                  overdue
                    ? "font-medium text-destructive"
                    : "text-muted-foreground"
                )}
              >
                {/* Noi bang chu, khong chi bang mau do. */}
                {overdue ? due.replace("Hạn", "Quá hạn") : due}
              </span>
            )}
          </div>
        </div>
        {actions && (
          <div className="flex shrink-0 py-0.5 pointer-coarse:-ml-1">
            {actions}
          </div>
        )}
      </div>
      {children}
    </div>
  )
}
