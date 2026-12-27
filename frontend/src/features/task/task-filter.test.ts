import { describe, expect, it } from "vitest"

import type { Today, TodayTask } from "@/features/today/today-api"
import type { Task } from "./task-api"
import {
  countWork,
  filterCards,
  filterSummary,
  isFiltering,
  NO_FILTER,
  tasksDue,
  toCards,
  type TaskFilter,
} from "./task-filter"

const TODAY = "2026-12-27"

function task(id: number, title: string, fields: Partial<Task> = {}): Task {
  return {
    id,
    title,
    status: "TODO",
    priority: "MEDIUM",
    progress: 0,
    blocked: false,
    tagIds: [],
    hasEligibleSubtasks: false,
    createdAt: "2026-12-20T00:00:00Z",
    updatedAt: "2026-12-20T00:00:00Z",
    ...fields,
  }
}

function due(id: number, date?: string, overdue = false): TodayTask {
  return { task: task(id, `viec ${id}`), effectiveDueDate: date, overdue }
}

function todayWith(fields: Partial<Today>): Today {
  return {
    timezone: "Asia/Ho_Chi_Minh",
    today: TODAY,
    now: "09:00",
    events: [],
    overdue: [],
    dueToday: [],
    nextDays: [],
    inProgress: [],
    activeGoals: [],
    doneLast7Days: 0,
    ...fields,
  }
}

function eventWith(item: TodayTask): Today["events"][number] {
  return { item: {} as Today["events"][number]["item"], task: item }
}

/** Cac the dang hien, dang "id cha:id con,id con". */
function shown(
  tasks: Task[],
  filter: Partial<TaskFilter>,
  today?: Today,
  kept?: number[]
): string[] {
  return filterCards(
    toCards(tasks),
    { ...NO_FILTER, ...filter },
    today,
    kept
  ).map(
    ({ task, subtasks }) =>
      `${task.id}:${subtasks.map((subtask) => subtask.id).join(",")}`
  )
}

/** Hai khoi con mo (1 co ba subtask, 5 dung mot minh) va mot khoi da xong. */
const WORK = [
  task(1, "Viết báo cáo", {
    status: "IN_PROGRESS",
    hasEligibleSubtasks: true,
    tagIds: [7],
    dueAt: "2026-12-30T10:00:00Z",
  }),
  task(2, "Chương hai", { parentTaskId: 1, status: "DONE" }),
  task(3, "Chương ba", { parentTaskId: 1, description: "Vẽ sơ đồ" }),
  task(4, "In quyển", { parentTaskId: 1, priority: "HIGH" }),
  task(5, "Đi chợ", { priority: "HIGH" }),
  task(6, "Báo cáo tuần trước", { status: "DONE" }),
]

describe("gom the", () => {
  it("subtask nam trong the cua cha, theo dung thu tu", () => {
    expect(shown(WORK, { status: "all" })).toEqual(["1:2,3,4", "5:", "6:"])
  })

  it("subtask co cha nam ngoai danh sach thi la mot the rieng", () => {
    expect(shown([task(3, "x", { parentTaskId: 1 })], {})).toEqual(["3:"])
  })
})

describe("trang thai", () => {
  it("mac dinh la khoi con mo, ke ca subtask da xong ben trong", () => {
    expect(shown(WORK, {})).toEqual(["1:2,3,4", "5:"])
  })

  it("mot trang thai thi xet tung viec; cha hien theo lam ngu canh", () => {
    expect(shown(WORK, { status: "DONE" })).toEqual(["1:2", "6:"])
    expect(shown(WORK, { status: "IN_PROGRESS" })).toEqual(["1:"])
    expect(shown(WORK, { status: "CANCELLED" })).toEqual([])
  })
})

describe("chu tim", () => {
  it("tim trong tieu de va mo ta, bo dau", () => {
    expect(shown(WORK, { search: "so do" })).toEqual(["1:3"])
    expect(shown(WORK, { search: "di cho" })).toEqual(["5:"])
  })

  it("cha khop thi ca khoi khop; chu nam o ca cha lan con cung khop", () => {
    expect(shown(WORK, { search: "bao cao" })).toEqual(["1:2,3,4"])
    expect(shown(WORK, { search: "bao cao chuong" })).toEqual(["1:2,3"])
  })
})

describe("uu tien va tag", () => {
  it("cua chinh no hoac cua task cha", () => {
    expect(shown(WORK, { priority: "HIGH" })).toEqual(["1:4", "5:"])
    expect(shown(WORK, { tagId: 7 })).toEqual(["1:2,3,4"])
    expect(shown(WORK, { tagId: 8 })).toEqual([])
  })
})

describe("han", () => {
  const today = todayWith({
    overdue: [due(10, "2026-12-26", true)],
    dueToday: [due(11, TODAY)],
    nextDays: [{ date: "2026-12-28", tasks: [due(12, "2026-12-28")] }],
    inProgress: [due(13)],
    events: [
      eventWith(due(20, "2026-12-25", true)),
      eventWith(due(21, TODAY)),
      eventWith(due(22, TODAY, true)),
      eventWith(due(23, "2027-01-03")),
      eventWith(due(24, "2027-01-04")),
      eventWith(due(25)),
      { item: {} as Today["events"][number]["item"], linkedTaskTitle: "x" },
    ],
  })

  it("lay dung phan loai cua trang Hom nay, ca viec nam trong dong su kien", () => {
    expect([...tasksDue(today, "overdue")]).toEqual([10, 20, 22])
    expect([...tasksDue(today, "today")]).toEqual([11, 21])
    expect([...tasksDue(today, "week")]).toEqual([12, 23])
  })

  it("chi viec trong moc do hien, cha hien theo lam ngu canh", () => {
    const tasks = [
      task(1, "cha", { hasEligibleSubtasks: true }),
      task(10, "tre", { parentTaskId: 1 }),
      task(11, "hom nay", { parentTaskId: 1 }),
      task(5, "khac"),
    ]
    expect(shown(tasks, { due: "overdue" }, today)).toEqual(["1:10"])
    expect(shown(tasks, { due: "overdue" })).toEqual([])
  })

  it("khong co han: viec la dang mo ma chinh no va cha deu khong co han", () => {
    const dueAt = "2026-12-30T10:00:00Z"
    const tasks = [
      ...WORK,
      task(30, "cha khong han", { hasEligibleSubtasks: true }),
      task(31, "con khong han", { parentTaskId: 30 }),
      task(32, "con co han", { parentTaskId: 30, dueAt }),
      task(33, "con da xong", { parentTaskId: 30, status: "DONE" }),
      task(40, "cha khong han, con deu co han", { hasEligibleSubtasks: true }),
      task(41, "con co han", { parentTaskId: 40, dueAt }),
    ]
    expect(shown(tasks, { due: "none" })).toEqual(["5:", "30:31"])
  })
})

describe("ket hop va viec giu lai", () => {
  it("moi dieu kien phai thoa cung luc", () => {
    expect(shown(WORK, { tagId: 7, priority: "HIGH" })).toEqual(["1:4"])
    expect(shown(WORK, { search: "chuong", status: "DONE" })).toEqual(["1:2"])
  })

  it("viec dang mo khung sua va viec vua them luon hien", () => {
    expect(shown(WORK, { search: "di cho" }, undefined, [3])).toEqual([
      "1:3",
      "5:",
    ])
    expect(shown(WORK, { search: "di cho" }, undefined, [6])).toEqual([
      "5:",
      "6:",
    ])
  })
})

describe("dong ket qua", () => {
  const cards = toCards(WORK)

  it("dem subtask, the dung mot minh dem la mot", () => {
    expect(countWork(cards)).toBe(5)
  })

  it("chua loc gi thi chi noi dang an bao nhieu viec da dong", () => {
    expect(filterSummary(cards, NO_FILTER)).toBe(
      "Đang ẩn 1 việc đã xong hoặc đã hủy."
    )
    expect(filterSummary(toCards([task(5, "x")]), NO_FILTER)).toBe("")
  })

  it("dang loc thi noi so viec khop, va viec khop da dong", () => {
    const search = (text: string) => ({ ...NO_FILTER, search: text })
    expect(filterSummary(cards, search("chuong"))).toBe("2 việc khớp.")
    expect(filterSummary(cards, search("bao cao"))).toBe(
      "3 việc khớp. Có thêm 1 việc khớp đã xong hoặc đã hủy."
    )
    expect(filterSummary(cards, search("tuan truoc"))).toBe(
      "Không có việc nào khớp. Có thêm 1 việc khớp đã xong hoặc đã hủy."
    )
    expect(filterSummary(cards, { ...NO_FILTER, status: "all" })).toBe(
      "5 việc khớp."
    )
    expect(filterSummary(cards, { ...NO_FILTER, status: "DONE" })).toBe(
      "2 việc khớp."
    )
  })

  it("o tim chi co khoang trang thi chua phai la loc", () => {
    expect(isFiltering({ ...NO_FILTER, search: "  " })).toBe(false)
    expect(isFiltering({ ...NO_FILTER, search: "a" })).toBe(true)
    expect(isFiltering({ ...NO_FILTER, due: "none" })).toBe(true)
    expect(isFiltering({ ...NO_FILTER, tagId: 1 })).toBe(true)
    expect(isFiltering({ ...NO_FILTER, priority: "LOW" })).toBe(true)
    expect(isFiltering({ ...NO_FILTER, status: "all" })).toBe(true)
  })
})
