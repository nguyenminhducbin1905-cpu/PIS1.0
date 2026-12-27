import { useState } from "react"
import { Link } from "react-router"

import { useEvents } from "@/features/event/event-api"
import {
  countEventsLinkedToProject,
  keptEventsSentence,
} from "@/features/event/event-links"
import type { Task } from "@/features/task/task-api"
import { WorkForm, type GoalOption } from "@/features/work/work-form"
import { WorkMenu } from "@/features/work/work-menu"
import { WorkRow, type Recorded } from "@/features/work/work-row"
import type { WorkAction } from "@/features/work/work-status"
import { describeApiError } from "@/lib/api/errors"
import {
  useDeleteProject,
  useProjectAction,
  useUpdateProject,
  type Project,
} from "./project-api"

export const PROJECT_ERRORS = {
  400: "Dữ liệu không hợp lệ (tên tối đa 150 ký tự, ngày kết thúc phải từ ngày bắt đầu trở đi).",
  404: "Project không còn tồn tại.",
  409: "Goal đã đóng (xong hoặc đã cất): hãy khôi phục Goal trước hoặc chọn Goal khác.",
}

const STALE = "Trạng thái đã thay đổi, danh sách đã được làm mới."

/** 409 mang nghia khac nhau tuy hanh dong. */
const ACTION_CONFLICTS: Record<WorkAction, string> = {
  complete: "Chưa đánh dấu xong được: Project còn task đang mở.",
  archive: STALE,
  restore:
    "Không khôi phục được: Goal chứa Project này đã đóng (hãy khôi phục Goal trước), hoặc trạng thái đã thay đổi.",
  reopen:
    "Không mở lại được: Goal chứa Project này đã đóng (hãy khôi phục Goal trước), hoặc trạng thái đã thay đổi.",
}

/** Mot Project tren trang Goal: bam ten thi mo Task cua no; moi thao tac khac nam trong menu "⋯". */
export function ProjectItem({
  project,
  goals,
  tasks,
  recorded,
}: {
  project: Project
  goals: GoalOption[]
  /** Moi task, de dem so task se ve Inbox khi xoa Project. */
  tasks: Task[]
  recorded: Recorded
}) {
  // Dem su kien se mat lien ket Project khi xoa (SRS E5).
  const { data: events } = useEvents()
  const updateProject = useUpdateProject()
  const deleteProject = useDeleteProject()
  const projectAction = useProjectAction()
  const [editing, setEditing] = useState(false)
  const pending = projectAction.isPending || deleteProject.isPending

  function stopEditing() {
    updateProject.reset()
    setEditing(false)
  }

  function handleDelete() {
    const taskCount = tasks.filter(
      (task) => task.projectId === project.id
    ).length
    const consequence =
      taskCount > 0
        ? `${taskCount} task trong Project sẽ về Inbox.`
        : "Project chưa có task nào."
    const confirmed = window.confirm(
      `Xóa Project "${project.name}"? ${consequence} ` +
        keptEventsSentence(countEventsLinkedToProject(events ?? [], project.id))
    )
    if (confirmed) {
      deleteProject.mutate(project.id)
    }
  }

  if (editing) {
    return (
      <div className="p-2">
        <WorkForm
          initial={{
            name: project.name,
            description: project.description,
            startDate: project.startDate,
            dueDate: project.dueDate,
            goalId: project.goalId,
          }}
          goals={goals}
          submitLabel="Lưu"
          pending={updateProject.isPending}
          error={
            updateProject.isError
              ? describeApiError(updateProject.error, PROJECT_ERRORS)
              : null
          }
          onSubmit={(values) =>
            updateProject.mutate(
              { id: project.id, input: values },
              { onSuccess: stopEditing }
            )
          }
          onCancel={stopEditing}
        />
      </div>
    )
  }

  const act = (action: WorkAction) =>
    projectAction.mutate({ id: project.id, action })
  const problem = projectAction.isError
    ? describeApiError(projectAction.error, {
        404: PROJECT_ERRORS[404],
        409: ACTION_CONFLICTS[projectAction.variables.action],
      })
    : deleteProject.isError
      ? describeApiError(deleteProject.error, PROJECT_ERRORS)
      : null

  return (
    <WorkRow
      kind="Project"
      work={project}
      recorded={recorded}
      pending={pending}
      onComplete={() => act("complete")}
      title={
        <Link
          to={`/tasks?project=${project.id}`}
          className="tap-area min-w-0 text-[15px] font-medium break-words underline-offset-4 outline-none hover:underline focus-visible:underline"
        >
          {project.name}
        </Link>
      }
      menu={
        <WorkMenu
          name={project.name}
          status={project.status}
          pending={pending}
          onAction={act}
          onEdit={() => setEditing(true)}
          onDelete={handleDelete}
        />
      }
    >
      {problem && (
        <p role="alert" className="text-sm text-destructive">
          {problem}
        </p>
      )}
    </WorkRow>
  )
}
