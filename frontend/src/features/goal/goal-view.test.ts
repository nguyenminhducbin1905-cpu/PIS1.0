import { describe, expect, it } from "vitest"

import type { Project } from "@/features/project/project-api"
import type { Task } from "@/features/task/task-api"
import type { Goal } from "./goal-api"
import { countRecorded, groupByGoal } from "./goal-view"

const TIMES = {
  createdAt: "2026-12-20T00:00:00Z",
  updatedAt: "2026-12-20T00:00:00Z",
}

const goal = (id: number, status: Goal["status"] = "ACTIVE"): Goal => ({
  id,
  name: `goal ${id}`,
  status,
  ...TIMES,
})

const project = (
  id: number,
  goalId?: number,
  status: Project["status"] = "ACTIVE"
): Project => ({ id, goalId, name: `project ${id}`, status, ...TIMES })

const task = (id: number, fields: Partial<Task> = {}): Task => ({
  id,
  title: `viec ${id}`,
  status: "TODO",
  priority: "MEDIUM",
  progress: 0,
  blocked: false,
  tagIds: [],
  hasEligibleSubtasks: false,
  ...TIMES,
  ...fields,
})

/** Cac nhom, dang "goal:project,project"; "-" la khong thuoc Goal nao. */
function shown(...args: Parameters<typeof groupByGoal>): string[] {
  return groupByGoal(...args).map(
    (group) =>
      `${group.goal?.id ?? "-"}:${group.projects.map((one) => one.id).join(",")}`
  )
}

describe("groupByGoal", () => {
  const goals = [goal(1), goal(2), goal(3, "ARCHIVED"), goal(4, "ARCHIVED")]
  const projects = [
    project(10, 2),
    project(11, 1),
    project(12, 1, "ARCHIVED"),
    project(13),
    project(14, 3),
    project(15, 4, "ARCHIVED"),
    project(16, 1, "COMPLETED"),
  ]

  it("long Project vao Goal, Project khong thuoc Goal nao o cuoi", () => {
    expect(shown(goals, projects, true)).toEqual([
      "1:11,12,16",
      "2:10",
      "3:14",
      "4:15",
      "-:13",
    ])
  })

  it("an muc da cat, nhung Goal da cat con Project dang lam thi van hien", () => {
    expect(shown(goals, projects, false)).toEqual([
      "1:11,16",
      "2:10",
      "3:14",
      "-:13",
    ])
  })

  it("Goal chua co Project nao van hien", () => {
    expect(shown([goal(1)], [], false)).toEqual(["1:"])
  })

  it("chi xem mot Goal, hoac cac Project khong thuoc Goal nao", () => {
    expect(shown(goals, projects, false, 2)).toEqual(["2:10"])
    // Link thang toi mot Goal da cat thi van hien Goal do.
    expect(shown(goals, projects, false, 4)).toEqual(["4:"])
    expect(shown(goals, projects, false, "none")).toEqual(["-:13"])
  })
})

describe("countRecorded", () => {
  const tasks = [
    task(1, { projectId: 10, status: "DONE" }),
    task(2, { projectId: 10 }),
    task(3, { projectId: 10, status: "CANCELLED" }),
    task(4, { projectId: 10, hasEligibleSubtasks: true }),
    task(5, { projectId: 10, parentTaskId: 4, status: "DONE" }),
    task(6, { projectId: 11, status: "DONE" }),
    task(7),
  ]

  it("chi dem viec la khac Da huy, nhu cong thuc tien do", () => {
    expect(countRecorded(tasks, [10])).toEqual({ done: 2, total: 3 })
    expect(countRecorded(tasks, [10, 11])).toEqual({ done: 3, total: 4 })
  })

  it("Project chua co viec nao thi la 0", () => {
    expect(countRecorded(tasks, [12])).toEqual({ done: 0, total: 0 })
    expect(countRecorded(tasks, [])).toEqual({ done: 0, total: 0 })
  })
})
