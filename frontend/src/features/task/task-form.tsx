import { useId, useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { ColorDot } from "@/components/ui/color-dot"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Textarea } from "@/components/ui/textarea"
import type { ReminderInput } from "@/features/reminder/reminder-api"
import { ReminderDraftField } from "@/features/reminder/reminder-draft"
import { useReminderDraft } from "@/features/reminder/reminder-hooks"
import { ReminderNoteField } from "@/features/reminder/reminder-note-field"
import { taskPresets } from "@/features/reminder/reminder-presets"
import { fromDateTimeLocalValue, toDateTimeLocalValue } from "@/lib/format"
import { PRIORITIES, PRIORITY_LABELS, type Priority } from "./task-labels"

export type TaskFormValues = {
  title: string
  description?: string
  reminderNote?: string
  priority: Priority
  projectId?: number
  parentTaskId?: number
  /** Task ma task nay phai cho (rong = khong bi chan). */
  blockedByTaskId?: number
  estimatedMinutes?: number
  actualMinutes?: number
  tagIds: number[]
  /** Chi dung khi tao (ISO). Sau do han chi doi qua thao tac Doi han (luat R10). */
  dueAt?: string
}

/** closed = Project da dong (hoan thanh hoac cat di): khong dua viec dang mo vao duoc (R7). */
export type ProjectOption = { id: number; name: string; closed: boolean }
export type ParentOption = { id: number; title: string }
/** Task co the chan task khac; where = ten Project hoac Inbox de nguoi dung phan biet task trung ten. */
export type BlockerOption = { id: number; title: string; where: string }
export type TagOption = { id: number; name: string; color?: string }

type TaskFormProps = {
  mode: "create" | "edit"
  initial?: Partial<TaskFormValues>
  projects: ProjectOption[]
  /** Cac task thuong co the lam cha. */
  parents: ParentOption[]
  /** Cac task dang mo co the chon lam task chan; backend van kiem tra vong va quan he cha-con. */
  blockers: BlockerOption[]
  tags: TagOption[]
  /** Subtask luon cung Project voi cha nen khong chon Project rieng duoc (R2). */
  lockProject?: boolean
  /** Dang tao subtask cua mot cha co dinh, hoac task da co subtask nen khong thanh subtask duoc (R2). */
  lockParent?: boolean
  /** Form tao co khoi Nhac viec: nhac duoc tao sau khi task luu xong (SRS R12). */
  withReminders?: boolean
  submitLabel: string
  pending: boolean
  error: string | null
  /** reminders: gio nhac chon trong form tao (rong khi sua hoac khong chon). */
  onSubmit: (values: TaskFormValues, reminders: ReminderInput[]) => void
  onCancel?: () => void
}

function toMinutes(value: string): number | undefined {
  return value === "" ? undefined : Number(value)
}

export function TaskForm({
  mode,
  initial,
  projects,
  parents,
  blockers,
  tags,
  lockProject,
  lockParent,
  withReminders,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: TaskFormProps) {
  const [title, setTitle] = useState(initial?.title ?? "")
  const [description, setDescription] = useState(initial?.description ?? "")
  const [reminderNote, setReminderNote] = useState(initial?.reminderNote ?? "")
  const [priority, setPriority] = useState<Priority>(
    initial?.priority ?? "MEDIUM"
  )
  const [projectId, setProjectId] = useState(
    initial?.projectId === undefined ? "" : String(initial.projectId)
  )
  const [parentId, setParentId] = useState(
    initial?.parentTaskId === undefined ? "" : String(initial.parentTaskId)
  )
  const [blockerId, setBlockerId] = useState(
    initial?.blockedByTaskId === undefined
      ? ""
      : String(initial.blockedByTaskId)
  )
  const [estimated, setEstimated] = useState(
    initial?.estimatedMinutes === undefined
      ? ""
      : String(initial.estimatedMinutes)
  )
  const [actual, setActual] = useState(
    initial?.actualMinutes === undefined ? "" : String(initial.actualMinutes)
  )
  const [tagIds, setTagIds] = useState<number[]>(initial?.tagIds ?? [])
  const [dueAt, setDueAt] = useState(
    initial?.dueAt === undefined ? "" : toDateTimeLocalValue(initial.dueAt)
  )
  // Nut chon nhanh theo NGAY cua o han (chuoi "YYYY-MM-DDTHH:mm" nguoi dung chon, khong qua Date).
  const reminderPresets = taskPresets(
    dueAt === "" ? undefined : dueAt.slice(0, 10)
  )
  const reminders = useReminderDraft(reminderPresets)
  // Co the co nhieu form tren cung mot trang (them, sua, subtask), nen id phai khac nhau.
  const formId = useId()

  function toggleTag(id: number) {
    setTagIds((current) =>
      current.includes(id)
        ? current.filter((tagId) => tagId !== id)
        : [...current, id]
    )
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    onSubmit(
      {
        title: title.trim(),
        description: description.trim() || undefined,
        reminderNote: reminderNote.trim() || undefined,
        priority,
        projectId: projectId === "" ? undefined : Number(projectId),
        parentTaskId: parentId === "" ? undefined : Number(parentId),
        blockedByTaskId: blockerId === "" ? undefined : Number(blockerId),
        estimatedMinutes: toMinutes(estimated),
        actualMinutes: toMinutes(actual),
        tagIds,
        dueAt: mode === "create" ? fromDateTimeLocalValue(dueAt) : undefined,
      },
      mode === "create" && withReminders ? reminders.inputs : []
    )
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-3">
      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-title`}>Tiêu đề</Label>
        <Input
          id={`${formId}-title`}
          maxLength={255}
          required
          value={title}
          onChange={(event) => setTitle(event.target.value)}
        />
      </div>

      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-description`}>Mô tả</Label>
        <Textarea
          id={`${formId}-description`}
          value={description}
          onChange={(event) => setDescription(event.target.value)}
        />
      </div>

      <ReminderNoteField value={reminderNote} onChange={setReminderNote} />

      <div className="flex flex-wrap gap-3">
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-priority`}>Ưu tiên</Label>
          <NativeSelect
            id={`${formId}-priority`}
            value={priority}
            onChange={(event) => setPriority(event.target.value as Priority)}
          >
            {PRIORITIES.map((value) => (
              <option key={value} value={value}>
                {PRIORITY_LABELS[value]}
              </option>
            ))}
          </NativeSelect>
        </div>

        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-project`}>Project</Label>
          <NativeSelect
            id={`${formId}-project`}
            value={projectId}
            disabled={lockProject}
            onChange={(event) => setProjectId(event.target.value)}
          >
            <option value="">Inbox (không thuộc Project nào)</option>
            {projects.map((project) => (
              <option
                key={project.id}
                value={project.id}
                disabled={project.closed && String(project.id) !== projectId}
              >
                {project.closed ? `${project.name} (đã đóng)` : project.name}
              </option>
            ))}
          </NativeSelect>
        </div>
      </div>

      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-parent`}>Task cha</Label>
        <NativeSelect
          id={`${formId}-parent`}
          value={parentId}
          disabled={lockParent}
          onChange={(event) => setParentId(event.target.value)}
        >
          <option value="">Không có (task thường)</option>
          {parents.map((parent) => (
            <option key={parent.id} value={parent.id}>
              {parent.title}
            </option>
          ))}
        </NativeSelect>
      </div>

      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-blocker`}>Bị chặn bởi</Label>
        <NativeSelect
          id={`${formId}-blocker`}
          value={blockerId}
          onChange={(event) => setBlockerId(event.target.value)}
        >
          <option value="">Không bị chặn</option>
          {blockers.map((blocker) => (
            <option key={blocker.id} value={blocker.id}>
              {blocker.where
                ? `${blocker.title} (${blocker.where})`
                : blocker.title}
            </option>
          ))}
        </NativeSelect>
        <p className="text-xs text-muted-foreground">
          Chỉ là gợi ý hiển thị: task vẫn đổi trạng thái được. Hệ thống từ chối
          nếu tạo vòng chờ nhau, hoặc chặn giữa task cha và subtask của nó.
        </p>
      </div>

      <div className="flex flex-wrap gap-3">
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-estimated`}>Ước tính (phút)</Label>
          <Input
            id={`${formId}-estimated`}
            type="number"
            min={0}
            step={1}
            value={estimated}
            onChange={(event) => setEstimated(event.target.value)}
          />
        </div>
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-actual`}>Thực tế (phút)</Label>
          <Input
            id={`${formId}-actual`}
            type="number"
            min={0}
            step={1}
            value={actual}
            onChange={(event) => setActual(event.target.value)}
          />
        </div>
      </div>

      {mode === "create" && (
        <div className="flex flex-col gap-2">
          <Label htmlFor={`${formId}-due`}>Hạn (không bắt buộc)</Label>
          <Input
            id={`${formId}-due`}
            type="datetime-local"
            value={dueAt}
            onChange={(event) => setDueAt(event.target.value)}
          />
          <p className="text-xs text-muted-foreground">
            Có hạn thì PIS tự nhắc trước 1 giờ. Sau khi tạo, hạn chỉ đổi được
            bằng nút Đổi hạn (có ghi lịch sử).
          </p>
        </div>
      )}

      <fieldset className="flex flex-col gap-2">
        <legend className="mb-2 text-sm font-medium">Tag</legend>
        {tags.length === 0 ? (
          <p className="text-xs text-muted-foreground">Chưa có Tag nào.</p>
        ) : (
          <div className="flex flex-wrap gap-x-4 gap-y-2">
            {tags.map((tag) => (
              <label
                key={tag.id}
                className="flex cursor-pointer items-center gap-2 text-sm"
              >
                <Checkbox
                  checked={tagIds.includes(tag.id)}
                  onChange={() => toggleTag(tag.id)}
                />
                <ColorDot color={tag.color} />
                {tag.name}
              </label>
            ))}
          </div>
        )}
      </fieldset>

      {mode === "create" && withReminders && (
        <ReminderDraftField
          presets={reminderPresets}
          draft={reminders.draft}
          now={reminders.now}
          emptyHint="Chọn hạn để có nút nhắc nhanh, hoặc tự thêm giờ nhắc bên dưới."
          onChange={reminders.setDraft}
        />
      )}

      {error && (
        <p role="alert" className="text-sm text-destructive">
          {error}
        </p>
      )}

      <div className="flex items-center gap-2">
        <Button type="submit" disabled={pending}>
          {pending ? "Đang lưu..." : submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" variant="ghost" onClick={onCancel}>
            Đóng
          </Button>
        )}
      </div>
    </form>
  )
}
