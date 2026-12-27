import type { Project } from "@/features/project/project-api"
import type { Task } from "@/features/task/task-api"
import type { Goal } from "./goal-api"

/** Ham thuan cua trang Goal: gom Project vao Goal va dem viec da nhap. */

/** goal null: cac Project khong thuoc Goal nao. */
export type GoalGroup = { goal: Goal | null; projects: Project[] }

/**
 * Gom Project theo Goal, giu thu tu cua may chu; Project khong thuoc Goal nao nam o nhom cuoi. Muc da cat thi an, tru
 * Goal da cat ma ben trong con Project chua cat: cat Goal khong doi Project cua no (R7), nen Project do van phai thay.
 * Goal duoc chi dich danh (only) thi hien ca khi da cat.
 *
 * @param only chi mot Goal (id), chi cac Project khong thuoc Goal nao ("none"), hoac tat ca (null)
 */
export function groupByGoal(
  goals: Goal[],
  projects: Project[],
  showArchived: boolean,
  only: number | "none" | null = null
): GoalGroup[] {
  const visible = projects.filter(
    (project) => showArchived || project.status !== "ARCHIVED"
  )
  const groups: GoalGroup[] = goals
    .map((goal) => ({
      goal,
      projects: visible.filter((project) => project.goalId === goal.id),
    }))
    .filter(
      (group) =>
        showArchived ||
        group.goal.status !== "ARCHIVED" ||
        group.goal.id === only ||
        group.projects.length > 0
    )
  const alone = visible.filter((project) => project.goalId === undefined)
  if (alone.length > 0) {
    groups.push({ goal: null, projects: alone })
  }
  return only === null
    ? groups
    : groups.filter(({ goal }) =>
        only === "none" ? goal === null : goal?.id === only
      )
}

/**
 * Dem viec da nhap cua cac Project, cung nhung viec duoc tinh vao tien do (R1, R9): viec la khac Da huy. De con so 100%
 * luon di kem "tren bao nhieu viec".
 */
export function countRecorded(
  tasks: Task[],
  projectIds: number[]
): { done: number; total: number } {
  const counted = tasks.filter(
    (task) =>
      task.projectId !== undefined &&
      projectIds.includes(task.projectId) &&
      task.status !== "CANCELLED" &&
      !task.hasEligibleSubtasks
  )
  return {
    done: counted.filter((task) => task.status === "DONE").length,
    total: counted.length,
  }
}
