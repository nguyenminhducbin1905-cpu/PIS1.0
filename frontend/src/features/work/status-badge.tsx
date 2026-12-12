import { cn } from "@/lib/utils"
import { STATUS_LABELS, type WorkStatus } from "./work-status"

const STATUS_STYLES: Record<WorkStatus, string> = {
  ACTIVE: "bg-primary/10 text-primary",
  COMPLETED: "bg-emerald-500/15 text-emerald-700 dark:text-emerald-400",
  ARCHIVED: "bg-muted text-muted-foreground",
}

export function StatusBadge({ status }: { status: WorkStatus }) {
  return (
    <span
      className={cn(
        "shrink-0 rounded-full px-2 py-0.5 text-xs font-medium",
        STATUS_STYLES[status]
      )}
    >
      {STATUS_LABELS[status]}
    </span>
  )
}
