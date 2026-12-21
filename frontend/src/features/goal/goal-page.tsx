import { useState } from "react"
import { Link } from "react-router"

import { buttonVariants } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { Checkbox } from "@/components/ui/checkbox"
import { Label } from "@/components/ui/label"
import { StatusBadge } from "@/features/work/status-badge"
import { WorkActions } from "@/features/work/work-actions"
import { WorkForm } from "@/features/work/work-form"
import { workMeta } from "@/features/work/work-meta"
import { WorkProgress } from "@/features/work/work-progress"
import type { WorkAction } from "@/features/work/work-status"
import { describeApiError } from "@/lib/api/errors"
import { useCreateOnArrival } from "@/lib/url-filter"
import { cn } from "@/lib/utils"
import {
  useCreateGoal,
  useDeleteGoal,
  useGoalAction,
  useGoals,
  useUpdateGoal,
  type Goal,
} from "./goal-api"

const FORM_ERRORS = {
  400: "Dữ liệu không hợp lệ (tên tối đa 150 ký tự, ngày kết thúc phải từ ngày bắt đầu trở đi).",
  404: "Goal không còn tồn tại.",
}

const STALE = "Trạng thái đã thay đổi, danh sách đã được làm mới."

/** 409 mang nghia khac nhau tuy hanh dong. */
const ACTION_CONFLICTS: Record<WorkAction, string> = {
  complete:
    "Chưa hoàn thành được: Goal còn Project đang làm. Hãy hoàn thành hoặc cất các Project đó trước.",
  archive: STALE,
  restore: STALE,
  reopen: STALE,
}

export function GoalPage() {
  const { data: goals, isPending, isError, error } = useGoals()
  const createGoal = useCreateGoal()
  const updateGoal = useUpdateGoal()
  const deleteGoal = useDeleteGoal()
  const goalAction = useGoalAction()

  const [editingId, setEditingId] = useState<number | null>(null)
  // Doi key de form them duoc dat lai tu dau sau khi them thanh cong.
  const [createFormKey, setCreateFormKey] = useState(0)
  // Den tu menu "Tạo mới" cua trang Hom nay (?create=1): mo san khung Them Goal.
  const createOnArrival = useCreateOnArrival()
  const [showArchived, setShowArchived] = useState(false)

  const busy = goalAction.isPending || deleteGoal.isPending
  const visible = goals?.filter(
    (goal) => showArchived || goal.status !== "ARCHIVED"
  )
  const archivedCount =
    goals?.filter((goal) => goal.status === "ARCHIVED").length ?? 0

  function startEdit(goal: Goal) {
    updateGoal.reset()
    setEditingId(goal.id)
  }

  function cancelEdit() {
    updateGoal.reset()
    setEditingId(null)
  }

  function handleDelete(goal: Goal) {
    const confirmed = window.confirm(
      `Xóa Goal "${goal.name}"? Các Project của Goal này sẽ được giữ lại nhưng không còn thuộc Goal nào.`
    )
    if (confirmed) {
      deleteGoal.mutate(goal.id)
    }
  }

  const actionError = goalAction.isError
    ? describeApiError(goalAction.error, {
        404: FORM_ERRORS[404],
        409: goalAction.variables
          ? ACTION_CONFLICTS[goalAction.variables.action]
          : STALE,
      })
    : null

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold tracking-tight">Goal</h1>

      <CreatePanel
        title="Thêm Goal"
        defaultOpen={createOnArrival}
        autoFocus={createOnArrival}
      >
        <WorkForm
          key={createFormKey}
          submitLabel="Thêm Goal"
          pending={createGoal.isPending}
          error={
            createGoal.isError
              ? describeApiError(createGoal.error, FORM_ERRORS)
              : null
          }
          onSubmit={({ name, description, startDate, dueDate }) =>
            createGoal.mutate(
              { name, description, startDate, dueDate },
              { onSuccess: () => setCreateFormKey((key) => key + 1) }
            )
          }
        />
      </CreatePanel>

      <div className="flex items-center gap-2">
        <Checkbox
          id="show-archived-goals"
          checked={showArchived}
          onChange={(event) => setShowArchived(event.target.checked)}
        />
        <Label htmlFor="show-archived-goals">
          Hiện mục đã cất ({archivedCount})
        </Label>
      </div>

      {actionError && (
        <p role="alert" className="text-sm text-destructive">
          {actionError}
        </p>
      )}
      {deleteGoal.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(deleteGoal.error, FORM_ERRORS)}
        </p>
      )}

      {isPending && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(error)}
        </p>
      )}

      {visible && visible.length === 0 && (
        <p className="text-sm text-muted-foreground">Chưa có Goal nào.</p>
      )}

      {visible && visible.length > 0 && (
        <ul className="flex flex-col gap-3">
          {visible.map((goal) => (
            <li key={goal.id}>
              <Card>
                {editingId === goal.id ? (
                  <WorkForm
                    initial={{
                      name: goal.name,
                      description: goal.description,
                      startDate: goal.startDate,
                      dueDate: goal.dueDate,
                    }}
                    submitLabel="Lưu"
                    pending={updateGoal.isPending}
                    error={
                      updateGoal.isError
                        ? describeApiError(updateGoal.error, FORM_ERRORS)
                        : null
                    }
                    onSubmit={({ name, description, startDate, dueDate }) =>
                      updateGoal.mutate(
                        {
                          id: goal.id,
                          input: { name, description, startDate, dueDate },
                        },
                        { onSuccess: () => setEditingId(null) }
                      )
                    }
                    onCancel={cancelEdit}
                  />
                ) : (
                  <div className="flex flex-col gap-2">
                    <div className="flex items-center gap-2">
                      <span className="min-w-0 truncate font-medium">
                        {goal.name}
                      </span>
                      <StatusBadge status={goal.status} />
                      <Link
                        to={`/projects?goal=${goal.id}`}
                        className={cn(
                          buttonVariants({ variant: "ghost", size: "sm" }),
                          "ml-auto shrink-0"
                        )}
                      >
                        Xem project →
                      </Link>
                    </div>
                    {goal.description && (
                      <p className="text-sm text-muted-foreground">
                        {goal.description}
                      </p>
                    )}
                    {workMeta(goal) && (
                      <p className="text-xs text-muted-foreground">
                        {workMeta(goal)}
                      </p>
                    )}
                    <WorkProgress value={goal.progress} />
                    <WorkActions
                      status={goal.status}
                      pending={busy}
                      onEdit={() => startEdit(goal)}
                      onComplete={() =>
                        goalAction.mutate({ id: goal.id, action: "complete" })
                      }
                      onArchive={() =>
                        goalAction.mutate({ id: goal.id, action: "archive" })
                      }
                      onRestore={() =>
                        goalAction.mutate({ id: goal.id, action: "restore" })
                      }
                      onReopen={() =>
                        goalAction.mutate({ id: goal.id, action: "reopen" })
                      }
                      onDelete={() => handleDelete(goal)}
                    />
                  </div>
                )}
              </Card>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
