import { useState } from "react"
import { Link } from "react-router"

import { buttonVariants } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { Checkbox } from "@/components/ui/checkbox"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { useEvents } from "@/features/event/event-api"
import {
  countEventsLinkedToProject,
  keptEventsSentence,
} from "@/features/event/event-links"
import { useGoals } from "@/features/goal/goal-api"
import { useTasks } from "@/features/task/task-api"
import { StatusBadge } from "@/features/work/status-badge"
import { WorkActions } from "@/features/work/work-actions"
import { WorkForm, type GoalOption } from "@/features/work/work-form"
import { workMeta } from "@/features/work/work-meta"
import { WorkProgress } from "@/features/work/work-progress"
import type { WorkAction } from "@/features/work/work-status"
import { describeApiError } from "@/lib/api/errors"
import { cn } from "@/lib/utils"
import {
  parseIdFilter,
  useCreateOnArrival,
  useUrlParam,
} from "@/lib/url-filter"
import {
  useCreateProject,
  useDeleteProject,
  useProjectAction,
  useProjects,
  useUpdateProject,
  type Project,
} from "./project-api"

const FORM_ERRORS = {
  400: "Dữ liệu không hợp lệ (tên tối đa 150 ký tự, ngày kết thúc phải từ ngày bắt đầu trở đi).",
  404: "Project không còn tồn tại.",
  409: "Goal đã đóng (hoàn thành hoặc cất đi): hãy khôi phục Goal trước hoặc chọn Goal khác.",
}

const STALE = "Trạng thái đã thay đổi, danh sách đã được làm mới."

/** 409 mang nghia khac nhau tuy hanh dong. */
const ACTION_CONFLICTS: Record<WorkAction, string> = {
  complete: "Chưa hoàn thành được: Project còn task đang mở.",
  archive: STALE,
  restore:
    "Không khôi phục được: Goal chứa Project này đã đóng (hãy khôi phục Goal trước), hoặc trạng thái đã thay đổi.",
  reopen:
    "Không mở lại được: Goal chứa Project này đã đóng (hãy khôi phục Goal trước), hoặc trạng thái đã thay đổi.",
}

/** Gia tri cua o loc: "all", "none" (khong thuoc Goal nao) hoac id cua Goal. */
const FILTER_ALL = "all"
const FILTER_NONE = "none"

export function ProjectPage() {
  const { data: projects, isPending, isError, error } = useProjects()
  const { data: goals } = useGoals()
  // Dung de dem so task se ve Inbox khi xoa Project.
  const { data: allTasks } = useTasks("all")
  // Dem su kien se mat lien ket Project khi xoa (SRS E5).
  const { data: events } = useEvents()
  const createProject = useCreateProject()
  const updateProject = useUpdateProject()
  const deleteProject = useDeleteProject()
  const projectAction = useProjectAction()

  const [editingId, setEditingId] = useState<number | null>(null)
  // Doi key de form them duoc dat lai tu dau sau khi them thanh cong hoac doi bo loc.
  const [createFormKey, setCreateFormKey] = useState(0)
  // Bo loc Goal nam tren URL (?goal=3, ?goal=none) de trang Goal link thang toi day; id khong con ton tai la Tat ca.
  const [goalParam, setGoalParam] = useUrlParam("goal")
  // Den tu menu "Tạo mới" cua trang Hom nay (?create=1): mo san khung Them Project.
  const createOnArrival = useCreateOnArrival()
  const goalFilter =
    parseIdFilter(
      goalParam,
      [FILTER_NONE],
      goals?.map((goal) => goal.id)
    ) ?? FILTER_ALL
  const [showArchived, setShowArchived] = useState(false)

  const goalOptions: GoalOption[] = (goals ?? []).map((goal) => ({
    id: goal.id,
    name: goal.name,
    closed: goal.status !== "ACTIVE",
  }))
  const goalNames = new Map(goalOptions.map((goal) => [goal.id, goal.name]))
  const filterGoalId = /^\d+$/.test(goalFilter) ? Number(goalFilter) : undefined

  function matchesFilter(project: Project) {
    if (goalFilter === FILTER_ALL) {
      return true
    }
    if (goalFilter === FILTER_NONE) {
      return project.goalId === undefined
    }
    return project.goalId === filterGoalId
  }

  const inScope = projects?.filter(matchesFilter)
  const visible = inScope?.filter(
    (project) => showArchived || project.status !== "ARCHIVED"
  )
  const archivedCount =
    inScope?.filter((project) => project.status === "ARCHIVED").length ?? 0
  const busy = projectAction.isPending || deleteProject.isPending

  function startEdit(project: Project) {
    updateProject.reset()
    setEditingId(project.id)
  }

  function cancelEdit() {
    updateProject.reset()
    setEditingId(null)
  }

  function handleDelete(project: Project) {
    const taskCount =
      allTasks?.filter((task) => task.projectId === project.id).length ?? 0
    const consequence =
      taskCount > 0
        ? `${taskCount} task trong Project sẽ về Inbox.`
        : "Project chưa có task nào."
    const confirmed = window.confirm(
      `Xóa Project "${project.name}"? ${consequence} ` +
        keptEventsSentence(
          countEventsLinkedToProject(events ?? [], project.id)
        )
    )
    if (confirmed) {
      deleteProject.mutate(project.id)
    }
  }

  const actionError = projectAction.isError
    ? describeApiError(projectAction.error, {
        404: FORM_ERRORS[404],
        409: projectAction.variables
          ? ACTION_CONFLICTS[projectAction.variables.action]
          : STALE,
      })
    : null

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold tracking-tight">Project</h1>

      <CreatePanel
        title="Thêm Project"
        defaultOpen={createOnArrival}
        autoFocus={createOnArrival}
      >
        <WorkForm
          key={`${createFormKey}-${goalFilter}`}
          initial={{ name: "", goalId: filterGoalId }}
          goals={goalOptions}
          submitLabel="Thêm Project"
          pending={createProject.isPending}
          error={
            createProject.isError
              ? describeApiError(createProject.error, FORM_ERRORS)
              : null
          }
          onSubmit={(values) =>
            createProject.mutate(values, {
              onSuccess: () => setCreateFormKey((key) => key + 1),
            })
          }
        />
      </CreatePanel>

      <div className="flex flex-wrap items-center gap-4">
        <div className="flex items-center gap-2">
          <Label htmlFor="project-goal-filter">Goal</Label>
          <NativeSelect
            id="project-goal-filter"
            className="w-56"
            value={goalFilter}
            onChange={(event) =>
              setGoalParam(
                event.target.value === FILTER_ALL ? null : event.target.value
              )
            }
          >
            <option value={FILTER_ALL}>Tất cả</option>
            <option value={FILTER_NONE}>Không thuộc Goal nào</option>
            {goalOptions.map((goal) => (
              <option key={goal.id} value={goal.id}>
                {goal.name}
              </option>
            ))}
          </NativeSelect>
        </div>
        <div className="flex items-center gap-2">
          <Checkbox
            id="show-archived-projects"
            checked={showArchived}
            onChange={(event) => setShowArchived(event.target.checked)}
          />
          <Label htmlFor="show-archived-projects">
            Hiện mục đã cất ({archivedCount})
          </Label>
        </div>
      </div>

      {actionError && (
        <p role="alert" className="text-sm text-destructive">
          {actionError}
        </p>
      )}
      {deleteProject.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(deleteProject.error, FORM_ERRORS)}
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
        <p className="text-sm text-muted-foreground">Chưa có Project nào.</p>
      )}

      {visible && visible.length > 0 && (
        <ul className="flex flex-col gap-3">
          {visible.map((project) => (
            <li key={project.id}>
              <Card>
                {editingId === project.id ? (
                  <WorkForm
                    initial={{
                      name: project.name,
                      description: project.description,
                      startDate: project.startDate,
                      dueDate: project.dueDate,
                      goalId: project.goalId,
                    }}
                    goals={goalOptions}
                    submitLabel="Lưu"
                    pending={updateProject.isPending}
                    error={
                      updateProject.isError
                        ? describeApiError(updateProject.error, FORM_ERRORS)
                        : null
                    }
                    onSubmit={(values) =>
                      updateProject.mutate(
                        { id: project.id, input: values },
                        { onSuccess: () => setEditingId(null) }
                      )
                    }
                    onCancel={cancelEdit}
                  />
                ) : (
                  <div className="flex flex-col gap-2">
                    <div className="flex items-center gap-2">
                      <span className="min-w-0 truncate font-medium">
                        {project.name}
                      </span>
                      <StatusBadge status={project.status} />
                      <Link
                        to={`/tasks?project=${project.id}`}
                        className={cn(
                          buttonVariants({ variant: "ghost", size: "sm" }),
                          "ml-auto shrink-0"
                        )}
                      >
                        Xem task →
                      </Link>
                    </div>
                    <p className="text-xs text-muted-foreground">
                      {project.goalId === undefined
                        ? "Không thuộc Goal nào"
                        : `Goal: ${goalNames.get(project.goalId) ?? "?"}`}
                    </p>
                    {project.description && (
                      <p className="text-sm text-muted-foreground">
                        {project.description}
                      </p>
                    )}
                    {workMeta(project) && (
                      <p className="text-xs text-muted-foreground">
                        {workMeta(project)}
                      </p>
                    )}
                    <WorkProgress value={project.progress} />
                    <WorkActions
                      status={project.status}
                      pending={busy}
                      onEdit={() => startEdit(project)}
                      onComplete={() =>
                        projectAction.mutate({
                          id: project.id,
                          action: "complete",
                        })
                      }
                      onArchive={() =>
                        projectAction.mutate({
                          id: project.id,
                          action: "archive",
                        })
                      }
                      onRestore={() =>
                        projectAction.mutate({
                          id: project.id,
                          action: "restore",
                        })
                      }
                      onReopen={() =>
                        projectAction.mutate({
                          id: project.id,
                          action: "reopen",
                        })
                      }
                      onDelete={() => handleDelete(project)}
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
