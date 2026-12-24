import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"

import { forgetConversation } from "@/features/assistant/assistant-api"
import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { saveFile } from "@/lib/save-file"

type Schemas = components["schemas"]

export type DataSummary = Schemas["DataSummaryResponse"]
export type TableCount = Schemas["TableCount"]
export type WipeRequest = Schemas["DataWipeRequest"]
export type WipeResult = Schemas["DataWipeResponse"]

export const DATA_SUMMARY_KEY = ["data-summary"] as const

/** Ten file du phong khi may chu khong gui Content-Disposition. */
const FALLBACK_FILE_NAME = "pis-export.json"

/** So dong tung bang, Xoa toan bo dang bat hay tat (SRS D6). */
export function useDataSummary() {
  return useQuery({
    queryKey: DATA_SUMMARY_KEY,
    queryFn: () => api.get<DataSummary>("/api/data/summary"),
  })
}

/** Tai file xuat (SRS D2, D11): fetch kem token roi luu thanh file, ten theo may chu. */
export function useDownloadExport() {
  return useMutation({
    mutationFn: async () => {
      const { blob, fileName } = await api.download("/api/data/export")
      saveFile(blob, fileName ?? FALLBACK_FILE_NAME)
    },
  })
}

/**
 * Xoa toan bo (SRS D8, D9). Xong thi lam moi MOI du lieu da luu tam cua giao dien (moi trang deu doc du lieu vua
 * bi xoa), trong do co so dong cua trang Du lieu.
 */
export function useWipeData() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: (request: WipeRequest) =>
      api.post<WipeResult>("/api/data/wipe", request),
    onSuccess: () => {
      forgetConversation(queryClient)
      return queryClient.invalidateQueries()
    },
  })
}
