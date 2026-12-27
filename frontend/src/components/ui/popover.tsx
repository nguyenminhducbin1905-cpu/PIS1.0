import * as React from "react"
import { Popover as PopoverPrimitive } from "@base-ui/react/popover"

import { cn } from "@/lib/utils"

/**
 * Hop noi dung chung cho phan it dung: bo loc cua trang Task, nut "?" cua Tro ly, bang phim tat. Dong khi bam ra ngoai
 * hoac nhan Esc, va tra focus ve nut mo.
 */
function Popover({
  trigger,
  title,
  side = "bottom",
  align = "end",
  open,
  onOpenChange,
  className,
  children,
}: {
  /** Nut mo hop (mot Button). */
  trigger: React.ReactElement
  title: string
  side?: "bottom" | "top" | "right"
  align?: "start" | "end"
  /** Che do dieu khien, khi hop con mo duoc bang phim tat. */
  open?: boolean
  onOpenChange?: (open: boolean) => void
  className?: string
  children: React.ReactNode
}) {
  return (
    <PopoverPrimitive.Root
      open={open}
      onOpenChange={(next) => onOpenChange?.(next)}
    >
      <PopoverPrimitive.Trigger render={trigger} />
      <PopoverPrimitive.Portal>
        <PopoverPrimitive.Positioner side={side} align={align} sideOffset={6}>
          <PopoverPrimitive.Popup
            className={cn(
              "flex max-h-(--available-height) w-80 max-w-[calc(100vw-2rem)] origin-(--transform-origin) flex-col gap-3 overflow-y-auto rounded-xl bg-popover p-4 text-sm text-popover-foreground shadow-lg ring-1 ring-black/5 outline-hidden transition-[scale,opacity] duration-100 data-ending-style:scale-[0.98] data-ending-style:opacity-0 data-starting-style:scale-[0.98] data-starting-style:opacity-0",
              className
            )}
          >
            <PopoverPrimitive.Title className="font-semibold">
              {title}
            </PopoverPrimitive.Title>
            {children}
          </PopoverPrimitive.Popup>
        </PopoverPrimitive.Positioner>
      </PopoverPrimitive.Portal>
    </PopoverPrimitive.Root>
  )
}

export { Popover }
