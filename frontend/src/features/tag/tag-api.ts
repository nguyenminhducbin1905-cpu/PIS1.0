import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type Tag = Schemas["TagResponse"]
export type TagInput = Schemas["TagRequest"]

const TAGS_URL = "/api/tags"
const TAGS_KEY = ["tags"] as const

export function useTags() {
  return useQuery({
    queryKey: TAGS_KEY,
    queryFn: () => api.get<Tag[]>(TAGS_URL),
  })
}

/** Sau khi them/sua/xoa: lam moi danh sach (mutation cho den khi danh sach tai xong). */
function useRefreshTags() {
  const queryClient = useQueryClient()

  return () => queryClient.invalidateQueries({ queryKey: TAGS_KEY })
}

export function useCreateTag() {
  const refreshTags = useRefreshTags()

  return useMutation({
    mutationFn: (input: TagInput) => api.post<Tag>(TAGS_URL, input),
    onSuccess: refreshTags,
  })
}

export function useUpdateTag() {
  const refreshTags = useRefreshTags()

  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: TagInput }) =>
      api.put<Tag>(`${TAGS_URL}/${id}`, input),
    onSuccess: refreshTags,
  })
}

export function useDeleteTag() {
  const refreshTags = useRefreshTags()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${TAGS_URL}/${id}`),
    // Ke ca khi loi 404 (tag da bi xoa o noi khac) cung tai lai de danh sach dung.
    onSettled: refreshTags,
  })
}
