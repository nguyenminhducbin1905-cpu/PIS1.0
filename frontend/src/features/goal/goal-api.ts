import { useMutation, useQuery } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { GOALS_KEY, useRefreshWork } from "@/features/work/work-queries"
import type { WorkAction } from "@/features/work/work-status"

type Schemas = components["schemas"]

export type Goal = Schemas["GoalResponse"]
export type GoalInput = Schemas["GoalRequest"]

const GOALS_URL = "/api/goals"

export function useGoals() {
  return useQuery({
    queryKey: GOALS_KEY,
    queryFn: () => api.get<Goal[]>(GOALS_URL),
  })
}

export function useCreateGoal() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: (input: GoalInput) => api.post<Goal>(GOALS_URL, input),
    onSuccess: refresh,
  })
}

export function useUpdateGoal() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: GoalInput }) =>
      api.put<Goal>(`${GOALS_URL}/${id}`, input),
    onSuccess: refresh,
  })
}

export function useDeleteGoal() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${GOALS_URL}/${id}`),
    // Ke ca khi loi cung tai lai de danh sach dung voi may chu.
    onSettled: refresh,
  })
}

/** complete, archive, restore hoac reopen mot Goal. */
export function useGoalAction() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: ({ id, action }: { id: number; action: WorkAction }) =>
      api.post<Goal>(`${GOALS_URL}/${id}/${action}`),
    // 409 thuong co nghia la giao dien dang cu: tai lai de hien trang thai that.
    onSettled: refresh,
  })
}
