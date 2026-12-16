/**
 * Dem su kien bi mat lien ket khi xoa task hoac Project (SRS E5: su kien duoc giu lai, chi mat lien ket). Ham
 * thuan, dung de hop xac nhan xoa noi dung hau qua.
 */

type LinkedEvent = { taskId?: number; projectId?: number }
type TaskNode = { id: number; parentTaskId?: number }

/**
 * Su kien gan voi task hoac voi bat ky subtask nao cua no: xoa task cha thi subtask bi xoa theo (A3), nen su kien
 * cua subtask cung mat lien ket task.
 */
export function countEventsLinkedToTask(
  events: LinkedEvent[],
  tasks: TaskNode[],
  taskId: number
): number {
  const removed = new Set([
    taskId,
    ...tasks.filter((task) => task.parentTaskId === taskId).map((task) => task.id),
  ])
  return events.filter(
    (event) => event.taskId !== undefined && removed.has(event.taskId)
  ).length
}

/** Su kien gan voi Project: xoa Project thi su kien mat lien ket Project. */
export function countEventsLinkedToProject(
  events: LinkedEvent[],
  projectId: number
): number {
  return events.filter((event) => event.projectId === projectId).length
}

/** Cau hau qua cho hop xac nhan; rong khi khong co su kien nao. */
export function keptEventsSentence(count: number): string {
  return count > 0
    ? `${count} sự kiện trên lịch sẽ được giữ lại, chỉ mất liên kết. `
    : ""
}
