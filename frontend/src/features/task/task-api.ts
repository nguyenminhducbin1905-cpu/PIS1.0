import { useMutation, useQuery } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { TASKS_KEY, useRefreshWork } from "@/features/work/work-queries"

type Schemas = components["schemas"]

export type Task = Schemas["TaskResponse"]
export type TaskCreateInput = Schemas["TaskCreateRequest"]
export type TaskUpdateInput = Schemas["TaskUpdateRequest"]
export type Reschedule = Schemas["RescheduleResponse"]

/** Pham vi xem: tat ca, chi Inbox, hoac mot Project (id). */
export type TaskScope = "all" | "inbox" | number

const TASKS_URL = "/api/tasks"

function listUrl(scope: TaskScope): string {
  if (scope === "all") {
    return TASKS_URL
  }
  if (scope === "inbox") {
    return `${TASKS_URL}?inbox=true`
  }
  return `${TASKS_URL}?projectId=${scope}`
}

export function useTasks(scope: TaskScope) {
  return useQuery({
    queryKey: [...TASKS_KEY, "list", scope],
    queryFn: () => api.get<Task[]>(listUrl(scope)),
  })
}

export function useCreateTask() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: (input: TaskCreateInput) => api.post<Task>(TASKS_URL, input),
    onSuccess: refresh,
  })
}

export function useUpdateTask() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: TaskUpdateInput }) =>
      api.put<Task>(`${TASKS_URL}/${id}`, input),
    onSuccess: refresh,
  })
}

export function useDeleteTask() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${TASKS_URL}/${id}`),
    // Ke ca khi loi cung tai lai de danh sach dung voi may chu.
    onSettled: refresh,
  })
}

/** Cac thao tac doi trang thai, tien do, han cua mot task (luat R3, R6, R10 o backend). */
export type TaskCommand =
  | { type: "progress"; id: number; progress: number }
  | {
      type: "status"
      id: number
      status: Schemas["TaskStatusRequest"]["status"]
    }
  | { type: "reopen"; id: number }
  | { type: "cancel"; id: number }
  | { type: "reschedule"; id: number; dueAt?: string; reason?: string }

function runCommand(command: TaskCommand) {
  const base = `${TASKS_URL}/${command.id}`
  switch (command.type) {
    case "progress": {
      const body: Schemas["TaskProgressRequest"] = {
        progress: command.progress,
      }
      return api.put<Task>(`${base}/progress`, body)
    }
    case "status": {
      const body: Schemas["TaskStatusRequest"] = { status: command.status }
      return api.put<Task>(`${base}/status`, body)
    }
    case "reopen":
      return api.post<Task>(`${base}/reopen`)
    case "cancel":
      return api.post<Task>(`${base}/cancel`)
    case "reschedule": {
      const body: Schemas["TaskRescheduleRequest"] = {
        dueAt: command.dueAt,
        reason: command.reason,
      }
      return api.put<Task>(`${base}/due-at`, body)
    }
  }
}

export function useTaskCommand() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: runCommand,
    // 409 thuong co nghia la giao dien dang cu: tai lai de hien trang thai that.
    onSettled: refresh,
  })
}

/** Lich su doi han cua mot task; chi tai khi enabled (khi nguoi dung mo phan lich su). */
export function useReschedules(taskId: number, enabled: boolean) {
  return useQuery({
    queryKey: [...TASKS_KEY, "reschedules", taskId],
    queryFn: () => api.get<Reschedule[]>(`${TASKS_URL}/${taskId}/reschedules`),
    enabled,
  })
}
