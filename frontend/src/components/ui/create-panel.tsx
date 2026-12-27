import * as React from "react"

import { cn } from "@/lib/utils"

/**
 * Khung gap "Them ..." dung chung cho moi trang (Task, Goal, Project, Tag, Lich): mot cach them moi duy nhat. Dung the
 * details nen mo bang ban phim duoc. Trang doi key sau khi them thanh cong de khung ve trang thai ban dau (dong, hoac mo
 * voi defaultOpen nhu Tag, de nhap nhanh nhieu muc lien tiep).
 */
function CreatePanel({
  title,
  defaultOpen = false,
  open,
  onOpenChange,
  autoFocus = false,
  className,
  children,
}: {
  title: string
  defaultOpen?: boolean
  /** Che do dieu khien (trang Lich): trang giu trang thai mo, vi chi mot khung them/sua duoc mo moi luc. */
  open?: boolean
  onOpenChange?: (open: boolean) => void
  /** Mo san khi vao trang (menu "Tạo mới"): dua con tro vao o nhap dau tien. */
  autoFocus?: boolean
  className?: string
  children: React.ReactNode
}) {
  const ref = React.useRef<HTMLDetailsElement>(null)
  const startsOpen = open ?? defaultOpen

  // Chi chay luc gan khung: lan dau mo san thi focus o nhap dau tien.
  React.useEffect(() => {
    if (autoFocus && startsOpen) {
      ref.current
        ?.querySelector<HTMLElement>("input, textarea, select")
        ?.focus()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  return (
    <details
      ref={ref}
      open={startsOpen}
      onToggle={(event) => {
        const next = event.currentTarget.open
        if (onOpenChange && next !== open) {
          onOpenChange(next)
        }
      }}
      className={cn(
        "group rounded-2xl bg-card px-4 py-2.5 shadow-[0_1px_2px_rgb(0_0_0/0.04)] ring-1 ring-black/[0.04] open:pb-4",
        className
      )}
    >
      <summary className="flex cursor-pointer list-none items-center gap-2 text-sm font-medium select-none [&::-webkit-details-marker]:hidden">
        <span
          aria-hidden
          className="inline-flex size-6 items-center justify-center rounded-full bg-primary text-primary-foreground transition-transform group-open:rotate-45"
        >
          +
        </span>
        {title}
      </summary>
      <div className="mt-4">{children}</div>
    </details>
  )
}

export { CreatePanel }
