import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { TODAY_KEY } from "@/features/work/work-queries"

type Schemas = components["schemas"]

export type Suggestion = Schemas["SuggestionResponse"]
export type SuggestionAnswer = Schemas["SuggestionAnswerRequest"]["answer"]

const SUGGESTIONS_URL = "/api/suggestions"
/** Nam duoi khoa cua trang Hom nay: xoa viec hay su kien la mat de xuat ve no, nen lam moi cung luc. */
const SUGGESTIONS_KEY = [...TODAY_KEY, "suggestions"] as const

/** De xuat cua hom nay (SRS P7), tu lam moi nhu trang Hom nay (useToday). */
export function useSuggestions() {
  return useQuery({
    queryKey: SUGGESTIONS_KEY,
    queryFn: () => api.get<Suggestion[]>(SUGGESTIONS_URL),
    refetchInterval: 60_000,
    refetchOnWindowFocus: true,
  })
}

export function useAnswerSuggestion() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: ({ id, answer }: { id: number; answer: SuggestionAnswer }) =>
      api.post<Suggestion>(`${SUGGESTIONS_URL}/${id}/answer`, { answer }),
    // Ke ca khi loi (viec da xoa, hoac da sang ngay moi) cung tai lai de khung dung.
    onSettled: () =>
      queryClient.invalidateQueries({ queryKey: SUGGESTIONS_KEY }),
  })
}
