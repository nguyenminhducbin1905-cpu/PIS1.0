import {
  useMutation,
  useMutationState,
  type MutationState,
  type QueryClient,
} from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type Answer = Schemas["AnswerResponse"]
export type Source = Schemas["SourceResponse"]
type ChatResponse = Schemas["ChatResponse"]

/** Mot cau hoi cung cau tra loi cua no: dang cho, da xong, hoac loi. */
export type Exchange = MutationState<ChatResponse, Error, string>

/** Goc chung cua moi thu thuoc cuoc tro chuyen: cau hoi, va ban nhap Memory da luu. */
export const ASSISTANT_KEY = ["assistant"] as const
const ASK_KEY = [...ASSISTANT_KEY, "ask"]

/**
 * Hoi tro ly (SRS H1). Moi cau hoi la mot mutation duoc giu lai (gcTime), nen danh sach mutation chinh la cuoc tro
 * chuyen: doi trang giua chung khong mat, tai lai trang hay dang xuat thi het. May chu khong luu noi dung (H11).
 */
export function useAsk() {
  return useMutation({
    mutationKey: ASK_KEY,
    mutationFn: (question: string) =>
      api.post<ChatResponse>("/api/ai/chat", { question }),
    gcTime: Infinity,
  })
}

/** Cuoc tro chuyen tu luc mo trang web, cau cu o truoc. */
export function useConversation(): Exchange[] {
  return useMutationState({
    filters: { mutationKey: ASK_KEY },
    select: (mutation) => mutation.state as Exchange,
  })
}

/** Quen cuoc tro chuyen: dung khi Xoa toan bo, vi cau tra loi cu con ten viec va lich da xoa (SRS D11). */
export function forgetConversation(queryClient: QueryClient) {
  const mutations = queryClient.getMutationCache()
  mutations
    .findAll({ mutationKey: ASSISTANT_KEY })
    .forEach((mutation) => mutations.remove(mutation))
}
