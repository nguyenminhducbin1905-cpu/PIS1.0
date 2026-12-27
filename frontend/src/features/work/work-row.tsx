import type { ReactNode } from "react"

import { cn } from "@/lib/utils"
import { AllRecordedDone } from "./all-recorded-done"
import { StatusBadge } from "./status-badge"
import { workMeta } from "./work-meta"
import { WorkProgress } from "./work-progress"
import type { WorkStatus } from "./work-status"

type Work = {
  status: WorkStatus
  description?: string
  startDate?: string
  dueDate?: string
  completedAt?: string
  progress?: number
}

/** So viec la da nhap (khac Da huy) va so viec trong do da xong. */
export type Recorded = { done: number; total: number }

/**
 * Mot dong Goal hay Project: ten, tien do kem so viec da nhap, ngay, menu "⋯". May tinh: mot hang; dien thoai: tien do
 * xuong hang duoi. Dang lam la trang thai binh thuong nen khong gan nhan, chi gan khi Xong hoac Da cat.
 */
export function WorkRow({
  kind,
  work,
  recorded,
  lead,
  title,
  menu,
  pending,
  onComplete,
  children,
}: {
  kind: "Goal" | "Project"
  work: Work
  recorded: Recorded
  lead?: ReactNode
  title: ReactNode
  menu: ReactNode
  pending: boolean
  onComplete?: () => void
  /** Loi cua thao tac tren chinh dong nay. */
  children?: ReactNode
}) {
  const meta = workMeta(work)
  return (
    <div
      className={cn(
        "flex items-start gap-1 rounded-lg hover:bg-muted/50 has-focus-visible:bg-muted/50",
        !lead && "pl-2"
      )}
    >
      {lead}
      <div className="flex min-w-0 flex-1 flex-col gap-x-6 gap-y-1 py-1.5 sm:flex-row sm:items-start pointer-coarse:py-2.5">
        <div className="flex min-w-0 flex-1 flex-col gap-0.5">
          <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5 leading-5">
            {title}
            {work.status !== "ACTIVE" && <StatusBadge status={work.status} />}
          </div>
          {work.description && (
            <p
              title={work.description}
              className="line-clamp-2 text-sm text-muted-foreground"
            >
              {work.description}
            </p>
          )}
          {children}
        </div>
        <div className="flex shrink-0 flex-col gap-0.5 sm:w-64">
          <WorkProgress value={work.progress} />
          <p className="flex flex-wrap justify-between gap-x-3 text-xs text-muted-foreground tabular-nums">
            {recorded.total > 0 && (
              <span>
                {recorded.done}/{recorded.total} việc đã nhập
              </span>
            )}
            {meta && <span>{meta}</span>}
          </p>
          <AllRecordedDone
            kind={kind}
            status={work.status}
            progress={work.progress}
            disabled={pending}
            onComplete={onComplete}
          />
        </div>
      </div>
      <div className="flex shrink-0 py-0.5">{menu}</div>
    </div>
  )
}
