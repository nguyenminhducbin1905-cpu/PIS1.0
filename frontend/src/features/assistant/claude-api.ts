import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type ClaudeRequest = Schemas["ClaudeRequestResponse"]
export type ClaudePreview = Schemas["ClaudePreviewResponse"]
export type ClaudePreviewInput = Schemas["ClaudePreviewRequest"]
type ClaudeHistory = Schemas["ClaudeHistoryResponse"]

const CLAUDE_URL = "/api/ai/claude-requests"
const CLAUDE_KEY = ["claude"] as const

/** Trong luc doi Claude tra loi thi hoi lai may chu theo nhip nay (ms). */
const WAITING_INTERVAL = 2_000

/** Nut Hoi Claude dang bat hay tat, con may luot hom nay, va cac lan da gui (SRS H9). */
export function useClaude() {
  return useQuery({
    queryKey: CLAUDE_KEY,
    queryFn: () => api.get<ClaudeHistory>(CLAUDE_URL),
  })
}

/** Xem lai mot lan dang gui cho toi khi co ket cuc, roi tai lai lich su de hien ket cuc do. */
export function useWaitForClaude(id: number) {
  const queryClient = useQueryClient()

  useQuery({
    queryKey: [...CLAUDE_KEY, id],
    queryFn: async () => {
      const request = await api.get<ClaudeRequest>(`${CLAUDE_URL}/${id}`)
      if (request.status !== "SENDING") {
        await queryClient.invalidateQueries({
          queryKey: CLAUDE_KEY,
          exact: true,
        })
      }
      return request
    },
    refetchInterval: WAITING_INTERVAL,
  })
}

/** Dung ban xem truoc; chua gui gi cho Claude. */
export function usePreviewClaude() {
  return useMutation({
    mutationFn: (input: ClaudePreviewInput) =>
      api.post<ClaudePreview>(CLAUDE_URL, input),
  })
}

/** Dong y gui. removedLines: cac dong cua context ma chu bo tich. */
export function useSendClaude() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({
      id,
      removedLines,
    }: {
      id: number
      removedLines: number[]
    }) => api.post<ClaudeRequest>(`${CLAUDE_URL}/${id}/send`, { removedLines }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: CLAUDE_KEY }),
  })
}

/** Huy ban xem truoc, hoac xoa mot lan da gui. */
export function useDeleteClaude() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${CLAUDE_URL}/${id}`),
    // Ke ca khi loi 404 (da xoa o noi khac) cung tai lai de danh sach dung.
    onSettled: () =>
      queryClient.invalidateQueries({ queryKey: CLAUDE_KEY, exact: true }),
  })
}
