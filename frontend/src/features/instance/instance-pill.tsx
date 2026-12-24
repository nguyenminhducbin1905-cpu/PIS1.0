import { useQuery } from "@tanstack/react-query"

import { Pill } from "@/components/ui/pill"
import { api } from "@/lib/api/client"
import type { components } from "@/lib/api/schema"

type Instance = components["schemas"]["InstanceResponse"]

/** Ten moi truong (SRS D7), chi hien khi KHONG phai may chu, de khong nham du lieu thu voi du lieu that. */
export function InstancePill() {
  const { data } = useQuery({
    queryKey: ["instance"],
    queryFn: () => api.get<Instance>("/api/instance"),
    staleTime: Infinity,
  })
  if (!data?.label) {
    return null
  }
  return (
    <Pill
      tone="warning"
      title="Đây không phải bản trên máy chủ, dữ liệu ở đây là riêng"
    >
      {data.label}
    </Pill>
  )
}
