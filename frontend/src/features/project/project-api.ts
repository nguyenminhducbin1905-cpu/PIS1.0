import { useMutation, useQuery } from "@tanstack/react-query"

import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"
import { PROJECTS_KEY, useRefreshWork } from "@/features/work/work-queries"
import type { WorkAction } from "@/features/work/work-status"

type Schemas = components["schemas"]

export type Project = Schemas["ProjectResponse"]
export type ProjectInput = Schemas["ProjectRequest"]

const PROJECTS_URL = "/api/projects"

export function useProjects() {
  return useQuery({
    queryKey: PROJECTS_KEY,
    queryFn: () => api.get<Project[]>(PROJECTS_URL),
  })
}

export function useCreateProject() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: (input: ProjectInput) => api.post<Project>(PROJECTS_URL, input),
    onSuccess: refresh,
  })
}

export function useUpdateProject() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: ProjectInput }) =>
      api.put<Project>(`${PROJECTS_URL}/${id}`, input),
    onSuccess: refresh,
  })
}

export function useDeleteProject() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: (id: number) => api.delete(`${PROJECTS_URL}/${id}`),
    // Ke ca khi loi cung tai lai de danh sach dung voi may chu.
    onSettled: refresh,
  })
}

/** complete, archive, restore hoac reopen mot Project. */
export function useProjectAction() {
  const refresh = useRefreshWork()

  return useMutation({
    mutationFn: ({ id, action }: { id: number; action: WorkAction }) =>
      api.post<Project>(`${PROJECTS_URL}/${id}/${action}`),
    // 409 thuong co nghia la giao dien dang cu: tai lai de hien trang thai that.
    onSettled: refresh,
  })
}
