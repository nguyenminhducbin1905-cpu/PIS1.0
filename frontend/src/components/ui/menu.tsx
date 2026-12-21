import * as React from "react"

import { cn } from "@/lib/utils"

/**
 * Menu tha xuong dung chung (dua tren the details nen mo bang ban phim duoc, khong can thu vien). Dung cho "Thêm ▾"
 * cua task, Goal, Project va "Tạo mới" cua trang Hom nay. Tu dong khi bam ra ngoai, nhan Esc (tra focus ve nut mo),
 * hoac bam mot muc ben trong.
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
  const ref = React.useRef<HTMLDetailsElement>(null)
  const [open, setOpen] = React.useState(false)

  // Dong ca the details lan trang thai: su kien toggle cua trinh duyet den tre, nen khong chi dua vao state.
  const close = React.useCallback((focusSummary: boolean) => {
    if (ref.current) {
      ref.current.open = false
      if (focusSummary) {
        ref.current.querySelector("summary")?.focus()
      }
    }
    setOpen(false)
  }, [])

  React.useEffect(() => {
    if (!open) {
      return
    }
    function handlePointerDown(event: PointerEvent) {
      if (!ref.current?.contains(event.target as Node)) {
        close(false)
      }
    }
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        close(true)
      }
    }
    document.addEventListener("pointerdown", handlePointerDown)
    document.addEventListener("keydown", handleKeyDown)
    return () => {
      document.removeEventListener("pointerdown", handlePointerDown)
      document.removeEventListener("keydown", handleKeyDown)
    }
  }, [open, close])

  return (
    <details
      ref={ref}
      open={open}
      onToggle={(event) => setOpen(event.currentTarget.open)}
      onKeyDown={(event) => {
        if (event.key === "Escape" && ref.current?.open) {
          event.stopPropagation()
          close(true)
        }
      }}
      className={cn("relative", className)}
    >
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
        onClick={(event) => {
          if ((event.target as HTMLElement).closest("a, button")) {
            close(false)
          }
        }}
      >
        {children}
      </div>
    </details>
  )
}

export { Menu }
