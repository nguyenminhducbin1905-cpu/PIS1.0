import { useState } from "react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { Checkbox } from "@/components/ui/checkbox"
import { CreatePanel } from "@/components/ui/create-panel"
import { Label } from "@/components/ui/label"
import { PageHeader } from "@/components/ui/page-header"
import {
  useCreateProject,
  useProjects,
  type Project,
} from "@/features/project/project-api"
import { PROJECT_ERRORS, ProjectItem } from "@/features/project/project-item"
import { useTasks } from "@/features/task/task-api"
import { WorkForm, type GoalOption } from "@/features/work/work-form"
import { describeApiError } from "@/lib/api/errors"
import {
  parseIdFilter,
  useCreateOnArrival,
  useUrlParam,
} from "@/lib/url-filter"
import { useCreateGoal, useGoals } from "./goal-api"
import { GOAL_ERRORS, GoalItem } from "./goal-item"
import { countRecorded, groupByGoal } from "./goal-view"

/** Gia tri cua tham so goal: cac Project khong thuoc Goal nao. */
const NO_GOAL = "none"

/**
 * Trang Goal, long Project vao Goal cua no (27/12/2026, truoc do la hai trang). Bam ten Project thi mo Task. Trang khac
 * link toi mot Goal bang ?goal=3, hoac ?goal=none cho Project khong thuoc Goal nao; id khong con ton tai la xem tat ca.
 */
export function GoalPage() {
  const goals = useGoals()
  const projects = useProjects()
  const { data: tasks = [] } = useTasks("all")
  const createGoal = useCreateGoal()
  const createProject = useCreateProject()

  const [goalParam, setGoalParam] = useUrlParam("goal")
  const only = parseIdFilter(
    goalParam,
    [NO_GOAL],
    goals.data?.map((goal) => goal.id)
  )
  const onlyGoalId =
    only === null || only === NO_GOAL ? undefined : Number(only)
  const [showArchived, setShowArchived] = useState(false)

  // Den tu menu "Tạo mới" cua trang Hom nay: mo san dung khung Them.
  const goalOnArrival = useCreateOnArrival("goal")
  const projectOnArrival = useCreateOnArrival("project")
  // Doi key de form duoc dat lai tu dau sau khi them thanh cong.
  const [goalFormKey, setGoalFormKey] = useState(0)
  const [projectFormKey, setProjectFormKey] = useState(0)
  // Khung Them Project mo duoc tu menu cua mot Goal, luc do Goal duoc chon san. Doi key de con tro vao o Ten.
  const [projectPanel, setProjectPanel] = useState<{
    key: number
    open: boolean
    goalId?: number
  }>({ key: 0, open: projectOnArrival })
  const newProjectGoalId = projectPanel.goalId ?? onlyGoalId

  const goalOptions: GoalOption[] = (goals.data ?? []).map((goal) => ({
    id: goal.id,
    name: goal.name,
    closed: goal.status !== "ACTIVE",
  }))
  const loaded = goals.data !== undefined && projects.data !== undefined
  const loadError = goals.error ?? projects.error
  const groups = groupByGoal(
    goals.data ?? [],
    projects.data ?? [],
    showArchived,
    only === NO_GOAL ? NO_GOAL : (onlyGoalId ?? null)
  )
  const archivedCount = [
    ...(goals.data ?? []),
    ...(projects.data ?? []),
  ].filter((one) => one.status === "ARCHIVED").length

  /** Tien do Goal tinh ca Project da cat (R9), nen dem tren moi Project cua no chu khong chi cac dong dang hien. */
  function projectsOf(goalId: number) {
    return (projects.data ?? []).filter((project) => project.goalId === goalId)
  }

  function renderProjects(shown: Project[]) {
    return shown.map((project) => (
      <ProjectItem
        key={project.id}
        project={project}
        goals={goalOptions}
        tasks={tasks}
        recorded={countRecorded(tasks, [project.id])}
      />
    ))
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHeader title="Goal và Project">
        {archivedCount > 0 && (
          <Label htmlFor="show-archived" className="font-normal">
            <Checkbox
              id="show-archived"
              checked={showArchived}
              onChange={(event) => setShowArchived(event.target.checked)}
            />
            Hiện mục đã cất ({archivedCount})
          </Label>
        )}
      </PageHeader>

      <div className="flex flex-wrap items-start gap-3">
        <CreatePanel
          title="Thêm Goal"
          defaultOpen={goalOnArrival}
          autoFocus={goalOnArrival}
          className="min-w-44 flex-1 open:basis-full"
        >
          <WorkForm
            key={goalFormKey}
            submitLabel="Thêm Goal"
            pending={createGoal.isPending}
            error={
              createGoal.isError
                ? describeApiError(createGoal.error, GOAL_ERRORS)
                : null
            }
            onSubmit={({ name, description, startDate, dueDate }) =>
              createGoal.mutate(
                { name, description, startDate, dueDate },
                { onSuccess: () => setGoalFormKey((key) => key + 1) }
              )
            }
          />
        </CreatePanel>
        <CreatePanel
          key={projectPanel.key}
          title="Thêm Project"
          open={projectPanel.open}
          onOpenChange={(open) =>
            setProjectPanel((panel) => ({ ...panel, open, goalId: undefined }))
          }
          autoFocus
          className="min-w-44 flex-1 open:basis-full"
        >
          <WorkForm
            key={`${projectFormKey}-${newProjectGoalId}`}
            initial={{ name: "", goalId: newProjectGoalId }}
            goals={goalOptions}
            submitLabel="Thêm Project"
            pending={createProject.isPending}
            error={
              createProject.isError
                ? describeApiError(createProject.error, PROJECT_ERRORS)
                : null
            }
            onSubmit={(values) =>
              createProject.mutate(values, {
                onSuccess: () => setProjectFormKey((key) => key + 1),
              })
            }
          />
        </CreatePanel>
      </div>

      {only !== null && loaded && (
        <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
          {only === NO_GOAL
            ? "Đang xem các Project không thuộc Goal nào."
            : "Đang xem một Goal."}
          <Button
            size="sm"
            variant="outline"
            onClick={() => setGoalParam(null)}
          >
            Xem tất cả
          </Button>
        </div>
      )}

      {!loaded && !loadError && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {loadError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(loadError)}
        </p>
      )}

      {loaded && groups.length === 0 && (
        <p className="text-sm text-muted-foreground">
          {only === NO_GOAL
            ? "Không có Project nào nằm ngoài Goal."
            : archivedCount > 0
              ? "Mọi Goal và Project đều đã cất."
              : "Chưa có Goal nào. Bấm Thêm Goal ở trên để bắt đầu."}
        </p>
      )}

      {loaded && groups.length > 0 && (
        <ul className="flex flex-col gap-3">
          {groups.map(({ goal, projects: shown }) => (
            <li key={goal?.id ?? NO_GOAL}>
              <Card className="p-2">
                {goal === null ? (
                  <section className="flex flex-col gap-1">
                    <h2 className="px-2 pt-1 text-sm font-semibold text-muted-foreground">
                      Không thuộc Goal nào
                    </h2>
                    <div className="pl-2">{renderProjects(shown)}</div>
                  </section>
                ) : (
                  <GoalItem
                    goal={goal}
                    recorded={countRecorded(
                      tasks,
                      projectsOf(goal.id).map((project) => project.id)
                    )}
                    canComplete={projectsOf(goal.id).every(
                      (project) => project.status !== "ACTIVE"
                    )}
                    onAddProject={() =>
                      setProjectPanel(({ key }) => ({
                        key: key + 1,
                        open: true,
                        goalId: goal.id,
                      }))
                    }
                  >
                    {shown.length > 0 && renderProjects(shown)}
                  </GoalItem>
                )}
              </Card>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
