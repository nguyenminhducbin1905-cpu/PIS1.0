import {
  useMutation,
  useMutationState,
  useQueryClient,
  type MutationState,
  type QueryClient,
} from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Schemas = components["schemas"]

export type Answer = Schemas["AnswerResponse"]
export type Choice = Schemas["ChangeChoice"]
export type Source = Schemas["SourceResponse"]
type ChatResponse = Schemas["ChatResponse"]

/** Mot cau hoi cung cau tra loi cua no: dang cho, da xong, hoac loi. */
export type Exchange = MutationState<ChatResponse, Error, string>

/** Goc chung cua moi thu thuoc cuoc tro chuyen: cau hoi, va ban nhap Memory da luu. */
export const ASSISTANT_KEY = ["assistant"] as const
const ASK_KEY = [...ASSISTANT_KEY, "ask"]

function ask(question: string) {
  return api.post<ChatResponse>("/api/ai/chat", { question })
}

/**
 * Hoi tro ly (SRS H1). Moi cau hoi la mot mutation duoc giu lai (gcTime), nen danh sach mutation chinh la cuoc tro
 * chuyen: doi trang giua chung khong mat, tai lai trang hay dang xuat thi het. May chu khong luu noi dung (H11).
 */
export function useAsk() {
  return useMutation({
    mutationKey: ASK_KEY,
    mutationFn: ask,
    gcTime: Infinity,
  })
}

/** Nho PIS soan ban nhap tu o Them nhanh cua trang Hom nay (SRS TG9). Khong vao cuoc tro chuyen cua trang Tro ly. */
export function useDraftChange() {
  return useMutation({ mutationFn: ask })
}

/** Bam mot nut cua ban nhap thay doi (SRS TG9): chi nut Luu moi ghi vao so. */
export function usePressChange(
  options: { mutationKey?: readonly unknown[]; gcTime?: number } = {}
) {
  const queryClient = useQueryClient()
  return useMutation({
    ...options,
    mutationFn: (choice: Choice) =>
      api.post<Answer>(`/api/ai/changes/${choice.draftId}`, {
        action: choice.action,
      }),
    // Ghi roi thi lich, viec va nhac o moi trang deu co the da doi.
    onSuccess: (_, choice) =>
      choice.action === "SAVE" ? queryClient.invalidateQueries() : undefined,
  })
}

/**
 * Nut cua ban nhap trong cuoc tro chuyen. Ket qua giu lai cung cuoc tro chuyen, de doi trang roi quay lai van thay la da
 * luu hay chua. askedAt va index: ban nhap nao trong cuoc tro chuyen.
 */
export function useChange(askedAt: number, index: number) {
  const mutationKey = [...ASSISTANT_KEY, "change", askedAt, index]
  const results = useMutationState({
    filters: { mutationKey, status: "success" },
    select: (mutation) => mutation.state.data as Answer,
  })
  const press = usePressChange({ mutationKey, gcTime: Infinity })
  return { press, latest: results.at(-1) }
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
