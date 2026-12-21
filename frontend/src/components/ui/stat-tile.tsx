import * as React from "react"

import { Card } from "@/components/ui/card"
import { cn } from "@/lib/utils"

/** Mau cua o so: tren nen trang (mac dinh) hoac tren dai xanh cua trang Hom nay. Moi cap da kiem tuong phan. */
const TONES = {
  default: { box: "", label: "text-muted-foreground" },
  accent: {
    box: "bg-brand-300 text-brand-950 ring-0 shadow-none",
    label: "text-brand-950",
  },
  danger: {
    box: "bg-[#fbe3e1] text-[#a3261b] ring-0 shadow-none",
    label: "text-[#a3261b]",
  },
  glass: {
    box: "bg-white/12 text-white ring-1 ring-white/20 shadow-none",
    label: "text-white",
  },
} as const

export type StatTone = keyof typeof TONES

/**
 * O so lon cua giao dien Bento (trang Hom nay, Thong ke). Chi hien so may chu da tinh; "alert" to do khi so khac 0
 * (vi du Qua han, tren nen trang). note la dong phu nho ben duoi so.
 */
function StatTile({
  label,
  value,
  alert = false,
  note,
  tone = "default",
  className,
}: {
  label: string
  value: number | string
  alert?: boolean
  note?: React.ReactNode
  tone?: StatTone
  className?: string
}) {
  const colors = TONES[tone]
  return (
    <Card className={cn("flex flex-col gap-1", colors.box, className)}>
      <span className={cn("text-xs font-medium", colors.label)}>{label}</span>
      <span
        className={cn(
          "text-3xl font-semibold tracking-tight tabular-nums",
          alert && value !== 0 && "text-destructive"
        )}
      >
        {value}
      </span>
      {note && <span className={cn("text-xs", colors.label)}>{note}</span>}
    </Card>
  )
}

export { StatTile }
