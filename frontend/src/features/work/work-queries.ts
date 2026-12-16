import { useQueryClient } from "@tanstack/react-query"

export const GOALS_KEY = ["goals"] as const
export const PROJECTS_KEY = ["projects"] as const
export const TASKS_KEY = ["tasks"] as const
export const EVENTS_KEY = ["events"] as const

/**
 * Sau khi them/sua/xoa/doi trang thai Goal, Project hoac Task: lam moi ca bon danh sach, vi tien do Goal va
 * Project phu thuoc Task, xoa Goal doi goalId cua Project, xoa Project doi projectId cua Task (ve Inbox), va xoa
 * Task hay Project lam su kien mat lien ket (SRS E5). Cac khoa la tien to nen lam moi moi pham vi xem con.
 */
export function useRefreshWork() {
  const queryClient = useQueryClient()

  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: GOALS_KEY }),
      queryClient.invalidateQueries({ queryKey: PROJECTS_KEY }),
      queryClient.invalidateQueries({ queryKey: TASKS_KEY }),
      queryClient.invalidateQueries({ queryKey: EVENTS_KEY }),
    ])
}
