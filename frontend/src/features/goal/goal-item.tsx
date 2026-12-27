import { useState, type ReactNode } from "react"

import { ExpandButton } from "@/components/ui/expand-button"
import { MenuItem } from "@/components/ui/menu"
import { WorkForm } from "@/features/work/work-form"
import { WorkMenu } from "@/features/work/work-menu"
import { WorkRow, type Recorded } from "@/features/work/work-row"
import type { WorkAction } from "@/features/work/work-status"
import { describeApiError } from "@/lib/api/errors"
import {
  useDeleteGoal,
  useGoalAction,
  useUpdateGoal,
  type Goal,
} from "./goal-api"

export const GOAL_ERRORS = {
  400: "Dữ liệu không hợp lệ (tên tối đa 150 ký tự, ngày kết thúc phải từ ngày bắt đầu trở đi).",
  404: "Goal không còn tồn tại.",
}

const STALE = "Trạng thái đã thay đổi, danh sách đã được làm mới."

/** 409 mang nghia khac nhau tuy hanh dong. */
const ACTION_CONFLICTS: Record<WorkAction, string> = {
  complete:
    "Chưa đánh dấu xong được: Goal còn Project đang làm. Hãy đánh dấu xong hoặc cất các Project đó trước.",
  archive: STALE,
  restore: STALE,
  reopen: STALE,
}

/** Mot Goal va cac Project cua no (children) nam thut vao ben duoi. Bam ten hoac mui ten thi gap lai, mo ra. */
export function GoalItem({
  goal,
  recorded,
  canComplete,
  onAddProject,
  children,
}: {
  goal: Goal
  recorded: Recorded
  /** Khong con Project dang lam nao, nen danh dau xong duoc ngay (R8). */
  canComplete: boolean
  onAddProject: () => void
  /** Cac dong Project; bo trong khi Goal chua co Project nao. */
  children?: ReactNode
}) {
  const updateGoal = useUpdateGoal()
  const deleteGoal = useDeleteGoal()
  const goalAction = useGoalAction()
  const [editing, setEditing] = useState(false)
  const [open, setOpen] = useState(true)
  const pending = goalAction.isPending || deleteGoal.isPending

  function stopEditing() {
    updateGoal.reset()
    setEditing(false)
  }

  function handleDelete() {
    const confirmed = window.confirm(
      `Xóa Goal "${goal.name}"? Các Project của Goal này sẽ được giữ lại nhưng không còn thuộc Goal nào.`
    )
    if (confirmed) {
      deleteGoal.mutate(goal.id)
    }
  }

  const act = (action: WorkAction) => goalAction.mutate({ id: goal.id, action })
  const problem = goalAction.isError
    ? describeApiError(goalAction.error, {
        404: GOAL_ERRORS[404],
        409: ACTION_CONFLICTS[goalAction.variables.action],
      })
    : deleteGoal.isError
      ? describeApiError(deleteGoal.error, GOAL_ERRORS)
      : null

  return (
    <div className="flex flex-col">
      {editing ? (
        <div className="p-2">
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
                ? describeApiError(updateGoal.error, GOAL_ERRORS)
                : null
            }
            onSubmit={({ name, description, startDate, dueDate }) =>
              updateGoal.mutate(
                {
                  id: goal.id,
                  input: { name, description, startDate, dueDate },
                },
                { onSuccess: stopEditing }
              )
            }
            onCancel={stopEditing}
          />
        </div>
      ) : (
        <WorkRow
          kind="Goal"
          work={goal}
          recorded={recorded}
          pending={pending}
          onComplete={canComplete ? () => act("complete") : undefined}
          lead={
            <ExpandButton
              open={open}
              what={`các Project của ${goal.name}`}
              disabled={!children}
              onToggle={() => setOpen(!open)}
            />
          }
          title={
            <span className="min-w-0 text-base font-semibold break-words">
              {goal.name}
            </span>
          }
          menu={
            <WorkMenu
              name={goal.name}
              status={goal.status}
              pending={pending}
              onAction={act}
              onEdit={() => setEditing(true)}
              onDelete={handleDelete}
            >
              {goal.status === "ACTIVE" && (
                <MenuItem onClick={onAddProject}>Thêm Project</MenuItem>
              )}
            </WorkMenu>
          }
        >
          {problem && (
            <p role="alert" className="text-sm text-destructive">
              {problem}
            </p>
          )}
        </WorkRow>
      )}
      {open && (
        <div className="ml-4 border-l pl-4 empty:hidden">{children}</div>
      )}
    </div>
  )
}
