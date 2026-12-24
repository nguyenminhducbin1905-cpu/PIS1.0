import {
  useMutation,
  useMutationState,
  useQuery,
  useQueryClient,
} from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { ASSISTANT_KEY } from "./assistant-api"

type Schemas = components["schemas"]

export type Memory = Schemas["MemoryResponse"]
type EmbeddingProgress = Schemas["EmbeddingProgressResponse"]

const MEMORIES_URL = "/api/ai/memories"
const MEMORIES_KEY = ["memories"] as const
const EMBEDDINGS_URL = "/api/ai/embeddings"
const EMBEDDINGS_KEY = ["embeddings"] as const

/** Trong luc may chu dang lam vector thi hoi lai theo nhip nay (ms). */
const PROGRESS_INTERVAL = 2_000

/** Moi Memory, moi luu truoc (SRS H12). */
export function useMemories() {
  return useQuery({
    queryKey: MEMORIES_KEY,
    queryFn: () => api.get<Memory[]>(MEMORIES_URL),
  })
}

/** Phan tim theo nghia da san sang toi dau (SRS H5). Chua du thi tu hoi lai cho toi khi du. */
export function useEmbeddingProgress() {
  return useQuery({
    queryKey: EMBEDDINGS_KEY,
    queryFn: () => api.get<EmbeddingProgress>(EMBEDDINGS_URL),
    refetchInterval: ({ state }) =>
      state.data && state.data.ready < state.data.total
        ? PROGRESS_INTERVAL
        : false,
  })
}

/** Sau khi them, sua, xoa: danh sach doi, va so muc tim duoc cung doi. */
function useRefreshMemories() {
  const queryClient = useQueryClient()

  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: MEMORIES_KEY }),
      queryClient.invalidateQueries({ queryKey: EMBEDDINGS_KEY }),
    ])
}

export function useCreateMemory() {
  const refresh = useRefreshMemories()

  return useMutation({
    mutationFn: (content: string) =>
      api.post<Memory>(MEMORIES_URL, { content, source: "MANUAL" }),
    onSuccess: refresh,
  })
}

export function useUpdateMemory() {
  const refresh = useRefreshMemories()

  return useMutation({
    mutationFn: ({ id, content }: { id: number; content: string }) =>
      api.put<Memory>(`${MEMORIES_URL}/${id}`, { content }),
    onSuccess: refresh,
  })
}

export function useDeleteMemory() {
  const refresh = useRefreshMemories()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${MEMORIES_URL}/${id}`),
    // Ke ca khi loi 404 (da xoa o noi khac) cung tai lai de danh sach dung.
    onSettled: refresh,
  })
}

/** Bo het vector va lam lai tu dau (BR-22). */
export function useRebuildEmbeddings() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: () => api.post<void>(`${EMBEDDINGS_URL}/rebuild`),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: EMBEDDINGS_KEY }),
  })
}

/**
 * Luu ban nhap ma tro ly vua ghi lai (SRS H12). Giu lai ket qua cung cuoc tro chuyen, de doi trang roi quay lai van
 * thay la da luu, khong luu trung. askedAt: luc hoi, de biet la ban nhap nao.
 */
export function useSaveDraft(askedAt: number) {
  const refresh = useRefreshMemories()
  const mutationKey = [...ASSISTANT_KEY, "draft", askedAt]
  const [saved] = useMutationState({
    filters: { mutationKey, status: "success" },
    select: (mutation) => mutation.state.data as Memory,
  })
  const save = useMutation({
    mutationKey,
    mutationFn: (content: string) =>
      api.post<Memory>(MEMORIES_URL, { content, source: "CHAT" }),
    onSuccess: refresh,
    gcTime: Infinity,
  })
  return { save, saved: saved as Memory | undefined }
}
