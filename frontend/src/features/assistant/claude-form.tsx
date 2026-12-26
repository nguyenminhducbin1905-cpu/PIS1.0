import { useId, useState, type FormEvent, type ReactNode } from "react"

import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Textarea } from "@/components/ui/textarea"
import { useProjects } from "@/features/project/project-api"
import { describeApiError } from "@/lib/api/errors"
import { matchesSearch } from "./assistant-view"
import type { ClaudePreviewInput } from "./claude-api"
import { CLAUDE_ERRORS_BY_CODE, CLAUDE_ERRORS_BY_STATUS } from "./claude-view"
import { useMemories, type Memory } from "./memory-api"

/** Gioi han cua ai.claude_request.question. */
const MAX_QUESTION = 2000

function Option({
  checked,
  onChange,
  children,
}: {
  checked: boolean
  onChange: (checked: boolean) => void
  children: ReactNode
}) {
  return (
    <Label className="items-start leading-normal font-normal">
      <Checkbox
        className="mt-0.5"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
      />
      <span>{children}</span>
    </Label>
  )
}

/** Memory chon tung cai: khong bao gio gui het, va AI khong chon ho. */
function MemoryPicker({
  memories,
  chosen,
  onChange,
}: {
  memories: Memory[]
  chosen: number[]
  onChange: (chosen: number[]) => void
}) {
  const [search, setSearch] = useState("")

  return (
    <details>
      <summary className="cursor-pointer text-sm">
        Memory, chọn từng mục
        {chosen.length > 0 && ` (đã chọn ${chosen.length})`}
      </summary>
      <div className="mt-2 flex flex-col gap-2 pl-4">
        <Input
          type="search"
          aria-label="Tìm trong Memory"
          placeholder="Tìm trong Memory..."
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          // Enter trong o tim khong duoc hieu la bam nut cua ca form.
          onKeyDown={(event) => event.key === "Enter" && event.preventDefault()}
        />
        <ul className="flex max-h-60 flex-col gap-2 overflow-y-auto">
          {memories
            .filter((memory) => matchesSearch(memory.content, search))
            .map((memory) => (
              <li key={memory.id}>
                <Option
                  checked={chosen.includes(memory.id)}
                  onChange={(checked) =>
                    onChange(
                      checked
                        ? [...chosen, memory.id]
                        : chosen.filter((id) => id !== memory.id)
                    )
                  }
                >
                  {memory.content}
                </Option>
              </li>
            ))}
        </ul>
      </div>
    </details>
  )
}

/** Chu viet dieu can nho va chon Claude duoc xem gi trong dung mot lan nay (SRS H9). Chua gui gi. */
export function ClaudeForm({
  input,
  onChange,
  pending,
  error,
  onPreview,
}: {
  input: ClaudePreviewInput
  onChange: (input: ClaudePreviewInput) => void
  pending: boolean
  error: Error | null
  onPreview: () => void
}) {
  const { data: projects } = useProjects()
  const { data: memories = [] } = useMemories()
  const id = useId()

  function change(part: Partial<ClaudePreviewInput>) {
    onChange({ ...input, ...part })
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    onPreview()
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4 text-sm">
      <p className="text-muted-foreground">
        Dành cho việc khó: xếp lại lịch, chia nhỏ việc lớn, tìm vì sao hay trễ.
        Claude không nối vào PIS, chỉ nhận đúng bản cậu xem trước rồi đồng ý
        gửi. Mỗi lần gửi đều tốn tiền.
      </p>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor={`${id}-question`}>Nhờ Claude việc gì?</Label>
        <Textarea
          id={`${id}-question`}
          placeholder="Ví dụ: xếp lại các việc khóa luận cho kịp hạn nộp, mỗi tối tôi rảnh 2 giờ."
          maxLength={MAX_QUESTION}
          rows={3}
          required
          value={input.question}
          onChange={(event) => change({ question: event.target.value })}
        />
      </div>
      <fieldset className="flex flex-col gap-2">
        <legend className="mb-2 font-medium">
          Cho Claude xem gì trong lần này?
        </legend>
        <NativeSelect
          aria-label="Việc của Project nào"
          value={input.projectId ?? ""}
          onChange={(event) =>
            change({
              projectId: event.target.value
                ? Number(event.target.value)
                : undefined,
            })
          }
        >
          <option value="">Việc của mọi Project</option>
          {projects?.map((project) => (
            <option key={project.id} value={project.id}>
              Việc của {project.name}
            </option>
          ))}
        </NativeSelect>
        <Option
          checked={input.openTasks}
          onChange={(openTasks) => change({ openTasks })}
        >
          Việc chưa xong
        </Option>
        <Option
          checked={input.finishedTasks}
          onChange={(finishedTasks) => change({ finishedTasks })}
        >
          Việc đã xong trong 60 ngày qua, để hỏi vì sao hay trễ
        </Option>
        {(input.openTasks || input.finishedTasks) && (
          <div className="flex flex-col gap-2 pl-6">
            <Option
              checked={input.taskDescriptions}
              onChange={(taskDescriptions) => change({ taskDescriptions })}
            >
              Kèm mô tả của các việc trên
            </Option>
            <Option
              checked={input.rescheduleReasons}
              onChange={(rescheduleReasons) => change({ rescheduleReasons })}
            >
              Kèm lý do dời hạn của các việc trên
            </Option>
          </div>
        )}
        <Option
          checked={input.calendar}
          onChange={(calendar) => change({ calendar })}
        >
          Lịch sắp tới của mọi Project, để Claude xếp việc tránh lúc cậu bận
        </Option>
        {input.calendar && (
          <div className="flex flex-col gap-2 pl-6">
            <Option
              checked={input.eventDetails}
              onChange={(eventDetails) => change({ eventDetails })}
            >
              Kèm địa điểm và mô tả của các sự kiện trên
            </Option>
          </div>
        )}
        {memories.length > 0 && (
          <MemoryPicker
            memories={memories}
            chosen={input.memoryIds}
            onChange={(memoryIds) => change({ memoryIds })}
          />
        )}
      </fieldset>
      <Button
        type="submit"
        disabled={pending || input.question.trim() === ""}
        className="self-start"
      >
        {pending ? "Đang soạn..." : "Xem bản sẽ gửi"}
      </Button>
      {error && (
        <p role="alert" className="text-destructive">
          {describeApiError(
            error,
            CLAUDE_ERRORS_BY_STATUS,
            CLAUDE_ERRORS_BY_CODE
          )}
        </p>
      )}
    </form>
  )
}
