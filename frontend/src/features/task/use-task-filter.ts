import { useState } from "react"
import { useSearchParams } from "react-router"

import { parseChoice, parseIdFilter, useSetUrlParams } from "@/lib/url-filter"
import {
  DUE_FILTERS,
  NO_FILTER,
  STATUS_FILTERS,
  type TaskFilter,
} from "./task-filter"
import { PRIORITIES } from "./task-labels"

/** Phan bo loc nam tren URL. */
export type TaskFilterChoices = Omit<TaskFilter, "search">

/**
 * Bo loc cua trang Task (SRS R15). Cac o chon nam tren URL nen tai lai trang van giu, nhu o Xem; chu trong o tim chi
 * giu trong trang, nhu o tim Memory.
 */
export function useTaskFilter(tagIds?: readonly number[]) {
  const [params] = useSearchParams()
  const setParams = useSetUrlParams()
  const [search, setSearch] = useState("")
  const tagId = parseIdFilter(params.get("tag"), [], tagIds)

  const filter: TaskFilter = {
    search,
    status:
      parseChoice(params.get("status"), STATUS_FILTERS) ?? NO_FILTER.status,
    due: parseChoice(params.get("due"), DUE_FILTERS),
    priority: parseChoice(params.get("priority"), PRIORITIES),
    tagId: tagId === null ? null : Number(tagId),
  }

  function choose(patch: Partial<TaskFilterChoices>) {
    const next = { ...filter, ...patch }
    setParams({
      status: next.status === NO_FILTER.status ? null : next.status,
      due: next.due,
      priority: next.priority,
      tag: next.tagId === null ? null : String(next.tagId),
    })
  }

  return { filter, setSearch, choose }
}
