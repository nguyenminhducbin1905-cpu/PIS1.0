import * as React from "react"

import { cn } from "@/lib/utils"

/**
 * Mau nhan trang thai dang vien thuoc: nen pastel, chu dam cung tong. Moi cap da kiem tuong phan WCAG (tu 5,5:1 tro
 * len, README muc "Giao dien chung"). Nhan luon co chu, khong chi dung mau.
 */
const TONES = {
  neutral: "bg-[#efefec] text-[#4a4d45]",
  brand: "bg-[#e6f2d3] text-[#2e5a12]",
  success: "bg-[#ddf3e4] text-[#1b6a3a]",
  warning: "bg-[#fcefd5] text-[#7a4a00]",
  danger: "bg-[#fbe3e1] text-[#a3261b]",
  info: "bg-[#e0eefb] text-[#1d5b94]",
} as const

export type PillTone = keyof typeof TONES

function Pill({
  tone = "neutral",
  className,
  ...props
}: React.ComponentProps<"span"> & { tone?: PillTone }) {
  return (
    <span
      data-slot="pill"
      className={cn(
        "inline-flex max-w-full shrink-0 items-center rounded-full px-2.5 py-0.5 text-xs font-medium",
        TONES[tone],
        className
      )}
      {...props}
    />
  )
}

export { Pill }
