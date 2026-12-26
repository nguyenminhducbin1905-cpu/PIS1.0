import type { ReactNode } from "react"

import { Segmented } from "@/components/ui/segmented"
import { useUrlParam } from "@/lib/url-filter"
import { ChatPanel } from "./chat-panel"
import { useClaude } from "./claude-api"
import { ClaudePanel } from "./claude-panel"
import { MemoryPanel } from "./memory-panel"

const VIEWS = [
  { value: "chat", label: "Hỏi đáp" },
  { value: "claude", label: "Claude" },
  { value: "memory", label: "Memory" },
] as const

type View = (typeof VIEWS)[number]["value"]

const PANELS: Record<View, () => ReactNode> = {
  chat: ChatPanel,
  claude: ClaudePanel,
  memory: MemoryPanel,
}

/**
 * Trang Tro ly: hoi AI trong nha, nho Claude viec kho (SRS H9), va nhung dieu tro ly nho (SRS H12). Phan dang mo nam
 * tren URL de cac phan khac link toi. Claude dang tat thi khong hien phan cua no.
 */
export function AssistantPage() {
  const [param, setParam] = useUrlParam("view")
  const { data: claude } = useClaude()
  const view: View = param === "memory" || param === "claude" ? param : "chat"
  const Panel = PANELS[view]

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <h1 className="text-2xl font-semibold tracking-tight">Trợ lý</h1>
        <Segmented
          label="Phần của trang Trợ lý"
          options={VIEWS.filter(
            ({ value }) =>
              value !== "claude" || value === view || claude?.enabled
          )}
          value={view}
          onChange={(next) => setParam(next === "chat" ? null : next)}
        />
      </div>
      <Panel />
    </div>
  )
}
