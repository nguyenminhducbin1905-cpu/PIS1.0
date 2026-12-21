import * as React from "react"

import { Card } from "@/components/ui/card"
import { cn } from "@/lib/utils"

/**
 * O so lon cua giao dien Bento (trang Hom nay, Thong ke). Chi hien so may chu da tinh; "alert" to do khi so khac 0
 * (vi du Qua han). note la dong phu nho ben duoi so.
 */
function StatTile({
  label,
  value,
  alert = false,
  note,
  className,
}: {
  label: string
  value: number | string
  alert?: boolean
  note?: React.ReactNode
  className?: string
}) {
  return (
    <Card className={cn("flex flex-col gap-1", className)}>
      <span className="text-xs text-muted-foreground">{label}</span>
      <span
        className={cn(
          "text-3xl font-semibold tracking-tight tabular-nums",
          alert && value !== 0 && "text-destructive"
        )}
      >
        {value}
      </span>
      {note && <span className="text-xs text-muted-foreground">{note}</span>}
    </Card>
  )
}

export { StatTile }
