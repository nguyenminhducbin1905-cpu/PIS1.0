import type { Task, TaskCommand } from "./task-api"

/**
 * Hoan tac sau khi danh dau xong hay huy mot viec: moi dong viec chi can mot cu bam nen lo tay de hon. Dung lai dung cac
 * thao tac co san (Mo lai, dat tien do), khong them luat nao.
 */

/** Viec truoc khi dong, du de dua ve nhu cu. */
export type Closed = Pick<Task, "id" | "title" | "status" | "progress"> & {
  how: "done" | "cancelled"
}

/**
 * Loi moi Hoan tac cho mot thao tac vua thanh cong; null khi thao tac do khong dong viec nao. Task cha thi khong moi:
 * huy cha keo theo cac subtask dang mo (R6), ma Mo lai chi mo lai mot minh cha.
 */
export function closedBy(command: TaskCommand, before: Task): Closed | null {
  if (before.hasEligibleSubtasks) {
    return null
  }
  const { id, title, status, progress } = before
  if (command.type === "status" && command.status === "DONE") {
    return { id, title, status, progress, how: "done" }
  }
  return command.type === "cancel"
    ? { id, title, status, progress, how: "cancelled" }
    : null
}

/** Mo lai dua ve Chua lam, 0% (R3), nen viec dang lam do thi dat lai so phan tram cu, hoac trang thai Dang lam. */
export function undoSteps({ id, status, progress }: Closed): TaskCommand[] {
  const reopen: TaskCommand = { type: "reopen", id }
  if (progress > 0) {
    return [reopen, { type: "progress", id, progress }]
  }
  return status === "IN_PROGRESS"
    ? [reopen, { type: "status", id, status }]
    : [reopen]
}

/** key rieng cho tung loi moi, de loi moi sau khong thua huong dong ho hay loi cua loi moi truoc. */
export type UndoOffer = Closed & { key: number }

let offered: UndoOffer | null = null
let offers = 0
const listeners = new Set<() => void>()

/** Dat loi moi moi (thay loi moi cu), hoac null de cat di. Hien o UndoToast trong khung trang. */
export function offerUndo(closed: Closed | null) {
  offered = closed && { ...closed, key: ++offers }
  listeners.forEach((listener) => listener())
}

export function offeredUndo(): UndoOffer | null {
  return offered
}

export function subscribeUndo(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}
