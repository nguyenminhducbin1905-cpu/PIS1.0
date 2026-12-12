import { useQueryClient } from "@tanstack/react-query"

export const GOALS_KEY = ["goals"] as const
export const PROJECTS_KEY = ["projects"] as const

/**
 * Sau khi them/sua/xoa/doi trang thai Goal hoac Project: lam moi ca hai danh sach, vi tien do Goal
 * phu thuoc Project va xoa Goal doi goalId cua Project. Task sau nay cung dung lai ham nay.
 */
export function useRefreshWork() {
  const queryClient = useQueryClient()

  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: GOALS_KEY }),
      queryClient.invalidateQueries({ queryKey: PROJECTS_KEY }),
    ])
}
