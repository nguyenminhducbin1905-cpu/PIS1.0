import { Pill, type PillTone } from "@/components/ui/pill"
import { STATUS_LABELS, type WorkStatus } from "./work-status"

const STATUS_TONES: Record<WorkStatus, PillTone> = {
  ACTIVE: "brand",
  COMPLETED: "success",
  ARCHIVED: "neutral",
}

export function StatusBadge({ status }: { status: WorkStatus }) {
  return <Pill tone={STATUS_TONES[status]}>{STATUS_LABELS[status]}</Pill>
}
