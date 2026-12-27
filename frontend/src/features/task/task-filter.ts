import type { Today, TodayTask } from "@/features/today/today-api"
import { addDays } from "@/lib/local-date"
import { matchesSearch } from "@/lib/search"
import type { Task } from "./task-api"
import { isOpenStatus, type Priority, type TaskStatus } from "./task-labels"

/** Luat tim va loc cua trang Task (SRS R15), ham thuan. */

/** Mot the tren trang: task goc va cac subtask cua no. */
export type TaskCard = { task: Task; subtasks: Task[] }

/** Ba moc lay dung phan loai cua trang Hom nay (SRS T3 den T6). */
export type TimedDue = "overdue" | "today" | "week"
export type DueFilter = TimedDue | "none"
export const DUE_FILTERS: DueFilter[] = ["overdue", "today", "week", "none"]

/** "open": khoi con mo, ke ca subtask da dong ben trong; "all": moi khoi. */
export type StatusFilter = "open" | "all" | TaskStatus
export const STATUS_FILTERS: StatusFilter[] = [
  "open",
  "TODO",
  "IN_PROGRESS",
  "DONE",
  "CANCELLED",
  "all",
]

export type TaskFilter = {
  search: string
  status: StatusFilter
  due: DueFilter | null
  priority: Priority | null
  tagId: number | null
}

export const NO_FILTER: TaskFilter = {
  search: "",
  status: "open",
  due: null,
  priority: null,
  tagId: null,
}

/** Gom subtask theo cha; subtask co cha nam ngoai danh sach thi la mot the rieng. */
export function toCards(tasks: Task[]): TaskCard[] {
  const ids = new Set(tasks.map((task) => task.id))
  const cards = new Map<number, TaskCard>()
  for (const task of tasks) {
    if (task.parentTaskId === undefined || !ids.has(task.parentTaskId)) {
      cards.set(task.id, { task, subtasks: [] })
    }
  }
  for (const task of tasks) {
    if (!cards.has(task.id) && task.parentTaskId !== undefined) {
      cards.get(task.parentTaskId)?.subtasks.push(task)
    }
  }
  return [...cards.values()]
}

/**
 * Id cac viec cua mot moc han, lay tu chinh du lieu trang Hom nay nen hai trang khong bao gio lech nhau. Viec gan mot
 * su kien hom nay nam trong dong su kien do (T6), van tinh vao moc cua no, nhu lenh /tre.
 */
export function tasksDue(today: Today, due: TimedDue): Set<number> {
  const inEvents = today.events.flatMap((event) => event.task ?? [])
  const lastDay = addDays(today.today, 7)

  function pick(): TodayTask[] {
    switch (due) {
      case "overdue":
        return [...today.overdue, ...inEvents.filter((item) => item.overdue)]
      case "today":
        return [
          ...today.dueToday,
          ...inEvents.filter(
            (item) => !item.overdue && item.effectiveDueDate === today.today
          ),
        ]
      case "week":
        return [
          ...today.nextDays.flatMap((day) => day.tasks),
          ...inEvents.filter(
            ({ effectiveDueDate: date }) =>
              date !== undefined && date > today.today && date <= lastDay
          ),
        ]
    }
  }

  return new Set(pick().map((item) => item.task.id))
}

/** Viec la dang mo ma ca no lan task cha deu khong co han (han hieu luc, SRS T4). */
function hasNoDue(task: Task, parent?: Task): boolean {
  return (
    isOpenStatus(task.status) &&
    !task.hasEligibleSubtasks &&
    task.dueAt === undefined &&
    parent?.dueAt === undefined
  )
}

function hasStatus(
  task: Task,
  parent: Task | undefined,
  status: StatusFilter
): boolean {
  switch (status) {
    case "all":
      return true
    case "open":
      return isOpenStatus((parent ?? task).status)
    default:
      return task.status === status
  }
}

/** Moi dieu kien phai thoa cung luc. Chu, uu tien, tag cua task cha tinh cho ca cac subtask cua no. */
function matches(
  task: Task,
  parent: Task | undefined,
  { search, status, due, priority, tagId }: TaskFilter,
  timed: ReadonlySet<number>
): boolean {
  const family = parent ? [task, parent] : [task]
  return (
    hasStatus(task, parent, status) &&
    (due === null ||
      (due === "none" ? hasNoDue(task, parent) : timed.has(task.id))) &&
    (priority === null || family.some((one) => one.priority === priority)) &&
    (tagId === null || family.some((one) => one.tagIds.includes(tagId))) &&
    matchesSearch(
      family.map((one) => `${one.title} ${one.description ?? ""}`).join(" "),
      search
    )
  )
}

/**
 * The nao hien va hien subtask nao. Subtask khop thi task cha hien theo lam ngu canh; subtask khong khop thi an.
 *
 * @param today du lieu trang Hom nay, chi can khi loc theo ba moc gio
 * @param kept id luon hien du khong khop: viec dang mo khung sua, viec vua them
 */
export function filterCards(
  cards: TaskCard[],
  filter: TaskFilter,
  today?: Today,
  kept: readonly (number | undefined)[] = []
): TaskCard[] {
  const timed =
    today && filter.due !== null && filter.due !== "none"
      ? tasksDue(today, filter.due)
      : new Set<number>()

  return cards.flatMap((card) => {
    const subtasks = card.subtasks.filter(
      (task) =>
        kept.includes(task.id) || matches(task, card.task, filter, timed)
    )
    const shown =
      subtasks.length > 0 ||
      kept.includes(card.task.id) ||
      matches(card.task, undefined, filter, timed)
    return shown ? [{ task: card.task, subtasks }] : []
  })
}

/** So viec: dem subtask, the khong co subtask nao thi dem la mot (cung cach dem cua trang Hom nay va Thong ke). */
export function countWork(cards: TaskCard[]): number {
  return cards.reduce((sum, card) => sum + Math.max(card.subtasks.length, 1), 0)
}

export function isFiltering(filter: TaskFilter): boolean {
  return (
    filter.search.trim() !== "" ||
    filter.status !== NO_FILTER.status ||
    filter.due !== null ||
    filter.priority !== null ||
    filter.tagId !== null
  )
}

/** Dong ket qua duoi bo loc. Tim trong viec dang mo ma con viec khop da dong thi noi ra, de khoi tuong la mat viec. */
export function filterSummary(
  cards: TaskCard[],
  filter: TaskFilter,
  today?: Today
): string {
  const found = countWork(filterCards(cards, filter, today))
  const closed =
    filter.status === "open"
      ? countWork(filterCards(cards, { ...filter, status: "all" }, today)) -
        found
      : 0

  if (!isFiltering(filter)) {
    return closed > 0 ? `Đang ẩn ${closed} việc đã xong hoặc đã hủy.` : ""
  }
  const result = found > 0 ? `${found} việc khớp` : "Không có việc nào khớp"
  return closed > 0
    ? `${result}. Có thêm ${closed} việc khớp đã xong hoặc đã hủy.`
    : `${result}.`
}
