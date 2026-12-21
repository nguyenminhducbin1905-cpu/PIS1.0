import * as React from "react"

import { cn } from "@/lib/utils"

/**
 * Menu tha xuong dung chung (dua tren the details nen mo bang ban phim duoc, khong can thu vien). Dung cho "Thêm ▾"
 * cua task va "Tạo mới" cua trang Hom nay.
 */
function Menu({
  label,
  align = "start",
  className,
  summaryClassName,
  children,
}: {
  label: React.ReactNode
  align?: "start" | "end"
  className?: string
  summaryClassName?: string
  children: React.ReactNode
}) {
  return (
    <details className={cn("relative", className)}>
      <summary
        className={cn(
          "cursor-pointer list-none rounded-full px-2 py-1 text-sm text-muted-foreground select-none hover:text-foreground [&::-webkit-details-marker]:hidden",
          summaryClassName
        )}
      >
        {label}
      </summary>
      <div
        className={cn(
          "absolute z-10 mt-1 flex min-w-max flex-col gap-0.5 rounded-xl bg-popover p-1 text-popover-foreground shadow-lg ring-1 ring-black/5",
          align === "end" ? "right-0" : "left-0"
        )}
      >
        {children}
      </div>
    </details>
  )
}

export { Menu }
