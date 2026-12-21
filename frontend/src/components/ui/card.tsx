import * as React from "react"

import { cn } from "@/lib/utils"

type CardProps = React.ComponentProps<"div"> & {
  /** "strong": the den noi bat (chu trang). Mac dinh: the trang. */
  tone?: "default" | "strong"
}

/** The dung chung cua giao dien Bento: bo goc 18px, bong rat nhe, dem 16px. */
function Card({ tone = "default", className, ...props }: CardProps) {
  return (
    <div
      data-slot="card"
      className={cn(
        "rounded-2xl p-4 shadow-[0_1px_2px_rgb(0_0_0/0.04),0_1px_8px_rgb(0_0_0/0.03)]",
        tone === "default"
          ? "bg-card text-card-foreground ring-1 ring-black/[0.04]"
          : "bg-surface-strong text-white",
        className
      )}
      {...props}
    />
  )
}

export { Card }
