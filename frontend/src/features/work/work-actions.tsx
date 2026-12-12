import { Button } from "@/components/ui/button"
import type { WorkStatus } from "./work-status"

type WorkActionsProps = {
  status: WorkStatus
  pending: boolean
  onEdit: () => void
  onComplete: () => void
  onArchive: () => void
  onRestore: () => void
  onReopen: () => void
  onDelete: () => void
}

/** Nhom nut theo trang thai (luat R8): ACTIVE co Hoan thanh, COMPLETED co Mo lai, ARCHIVED co Khoi phuc. */
export function WorkActions({
  status,
  pending,
  onEdit,
  onComplete,
  onArchive,
  onRestore,
  onReopen,
  onDelete,
}: WorkActionsProps) {
  return (
    <div className="flex flex-wrap items-center gap-1">
      {status === "ACTIVE" && (
        <Button size="sm" disabled={pending} onClick={onComplete}>
          Hoàn thành
        </Button>
      )}
      {status === "COMPLETED" && (
        <Button
          size="sm"
          variant="outline"
          disabled={pending}
          onClick={onReopen}
        >
          Mở lại
        </Button>
      )}
      {status === "ARCHIVED" && (
        <Button
          size="sm"
          variant="outline"
          disabled={pending}
          onClick={onRestore}
        >
          Khôi phục
        </Button>
      )}
      {status !== "ARCHIVED" && (
        <Button
          size="sm"
          variant="ghost"
          disabled={pending}
          onClick={onArchive}
        >
          Cất đi
        </Button>
      )}
      <Button size="sm" variant="ghost" disabled={pending} onClick={onEdit}>
        Sửa
      </Button>
      <Button
        size="sm"
        variant="destructive"
        disabled={pending}
        onClick={onDelete}
      >
        Xóa
      </Button>
    </div>
  )
}
