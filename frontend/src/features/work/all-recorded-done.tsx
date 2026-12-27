import { Button } from "@/components/ui/button"
import type { WorkStatus } from "./work-status"

/**
 * Tien do la trung binh cua cac viec DA NHAP (SRS R9), nen 100% chua co nghia la Goal hay Project da xong: con viec thi
 * chu chua nhap. Dang lam ma moi viec da nhap deu xong thi noi ro dieu do ngay duoi thanh tien do.
 */
export function AllRecordedDone({
  kind,
  status,
  progress,
  disabled,
  onComplete,
}: {
  kind: "Goal" | "Project"
  status: WorkStatus
  progress?: number | null
  disabled?: boolean
  /** Co thi kem nut danh dau xong; bo trong khi chua danh dau duoc (Goal con Project dang lam). */
  onComplete?: () => void
}) {
  if (status !== "ACTIVE" || progress !== 100) {
    return null
  }
  return (
    <p className="flex flex-wrap items-center gap-x-2 text-xs text-[#7a4a00]">
      Mới xong việc đã nhập, {kind} vẫn đang làm.
      {onComplete && (
        <Button
          size="xs"
          variant="outline"
          disabled={disabled}
          onClick={onComplete}
        >
          Đánh dấu xong
        </Button>
      )}
    </p>
  )
}
