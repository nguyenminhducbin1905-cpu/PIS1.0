import { Segmented } from "@/components/ui/segmented"
import { useUrlParam } from "@/lib/url-filter"
import { ChatPanel } from "./chat-panel"
import { MemoryPanel } from "./memory-panel"

const VIEWS = [
  { value: "chat", label: "Hỏi đáp" },
  { value: "memory", label: "Memory" },
] as const

type View = (typeof VIEWS)[number]["value"]

/**
 * Trang Tro ly: hoi dap, va nhung dieu tro ly nho (SRS H12). Phan dang mo nam tren URL de nguon cua cau tra loi link
 * toi.
 */
export function AssistantPage() {
  const [param, setParam] = useUrlParam("view")
  const view: View = param === "memory" ? "memory" : "chat"

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Trợ lý</h1>
        <Segmented
          label="Phần của trang Trợ lý"
          options={[...VIEWS]}
          value={view}
          onChange={(next) => setParam(next === "chat" ? null : next)}
        />
      </div>
      {view === "memory" ? <MemoryPanel /> : <ChatPanel />}
    </div>
  )
}
