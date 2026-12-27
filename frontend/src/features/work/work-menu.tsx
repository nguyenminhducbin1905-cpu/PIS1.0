import type { ReactNode } from "react"

import { MenuItem, MenuSeparator, MoreMenu } from "@/components/ui/menu"
import type { WorkAction, WorkStatus } from "./work-status"

/**
 * Menu "⋯" cua mot Goal hay Project, muc theo trang thai (luat R8): dang lam thi danh dau xong duoc, xong thi mo lai, da
 * cat thi khoi phuc. Xoa vinh vien luon o cuoi, sau vach ngan, giong menu cua Task.
 */
export function WorkMenu({
  name,
  status,
  pending,
  onAction,
  onEdit,
  onDelete,
  children,
}: {
  name: string
  status: WorkStatus
  pending: boolean
  onAction: (action: WorkAction) => void
  onEdit: () => void
  onDelete: () => void
  /** Muc rieng cua tung loai, vi du "Thêm Project" cua Goal. */
  children?: ReactNode
}) {
  return (
    <MoreMenu name={name}>
      {status === "ACTIVE" && (
        <MenuItem disabled={pending} onClick={() => onAction("complete")}>
          Đánh dấu xong
        </MenuItem>
      )}
      {status === "COMPLETED" && (
        <MenuItem disabled={pending} onClick={() => onAction("reopen")}>
          Mở lại
        </MenuItem>
      )}
      {status === "ARCHIVED" && (
        <MenuItem disabled={pending} onClick={() => onAction("restore")}>
          Khôi phục
        </MenuItem>
      )}
      <MenuItem disabled={pending} onClick={onEdit}>
        Sửa
      </MenuItem>
      {children}
      {status !== "ARCHIVED" && (
        <MenuItem disabled={pending} onClick={() => onAction("archive")}>
          Cất đi
        </MenuItem>
      )}
      <MenuSeparator />
      <MenuItem danger disabled={pending} onClick={onDelete}>
        Xóa vĩnh viễn
      </MenuItem>
    </MoreMenu>
  )
}
