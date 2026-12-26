import { useId, useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Textarea } from "@/components/ui/textarea"
import type { ReminderInput } from "@/features/reminder/reminder-api"
import { ReminderDraftField } from "@/features/reminder/reminder-draft"
import { useReminderDraft } from "@/features/reminder/reminder-hooks"
import { ReminderNoteField } from "@/features/reminder/reminder-note-field"
import {
  defaultEventPresetKeys,
  eventPresets,
} from "@/features/reminder/reminder-presets"
import type { EventInput } from "./event-api"
import {
  toEventRequest,
  validateEventValues,
  type EventFormValues,
} from "./event-values"

/** closed = Project da dong; su kien van gan duoc (SRS E4: khong ap R7 cho su kien), chi ghi chu de nguoi dung biet. */
export type EventProjectOption = { id: number; name: string; closed: boolean }
/** where = ten Project hoac Inbox de phan biet task trung ten. */
export type EventTaskOption = {
  id: number
  title: string
  where: string
  projectId?: number
}

type EventFormProps = {
  initial: EventFormValues
  projects: EventProjectOption[]
  tasks: EventTaskOption[]
  submitLabel: string
  pending: boolean
  /** Loi tu may chu (da dich sang tieng Viet). */
  error: string | null
  /** Form tao co khoi Nhac viec: nhac duoc tao sau khi su kien luu xong (SRS R12). */
  withReminders?: boolean
  /** reminders: gio nhac chon trong form tao (rong khi sua hoac khong chon). */
  onSubmit: (input: EventInput, reminders: ReminderInput[]) => void
  onCancel?: () => void
}

/**
 * Form su kien. O ngay (type=date) va o gio (type=time) tra dung chuoi nguoi dung chon, khong qua mui gio trinh
 * duyet; may chu quy doi theo mui gio tai khoan (SRS E2). Ngay ket thuc BAO GOM.
 */
export function EventForm({
  initial,
  projects,
  tasks,
  submitLabel,
  pending,
  error,
  withReminders,
  onSubmit,
  onCancel,
}: EventFormProps) {
  const [values, setValues] = useState<EventFormValues>(initial)
  // Nut chon nhanh di theo ngay gio bat dau dang nhap; "truoc 15 phut" bat san khi tao su kien co gio (SRS R12).
  const reminderPresets = eventPresets(values)
  const reminders = useReminderDraft(
    reminderPresets,
    defaultEventPresetKeys(initial)
  )
  const [localError, setLocalError] = useState<string | null>(null)
  // Co the co nhieu form tren cung mot trang (them va sua), nen id phai khac nhau.
  const formId = useId()

  function update(patch: Partial<EventFormValues>) {
    setValues((current) => {
      const next = { ...current, ...patch }
      // Doi ngay bat dau sang sau ngay ket thuc thi keo ngay ket thuc theo, cho nguoi dung khoi sua hai lan.
      if (patch.startDate !== undefined && next.endDate < next.startDate) {
        next.endDate = next.startDate
      }
      return next
    })
    setLocalError(null)
  }

  function handleTaskChange(value: string) {
    if (value === "") {
      update({ taskId: undefined })
      return
    }
    const task = tasks.find((option) => option.id === Number(value))
    // Tien dien Project cua task (may chu cung tu dien neu de trong, va bao 400 neu lech, SRS E4).
    update({
      taskId: Number(value),
      projectId: task?.projectId ?? values.projectId,
    })
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const problem = validateEventValues(values)
    if (problem) {
      setLocalError(problem)
      return
    }
    onSubmit(toEventRequest(values), withReminders ? reminders.inputs : [])
  }

  const shownError = localError ?? error
  const selectedTask = tasks.find((option) => option.id === values.taskId)
  const projectLocked =
    selectedTask !== undefined && selectedTask.projectId !== undefined

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-3">
      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-title`}>Tiêu đề</Label>
        <Input
          id={`${formId}-title`}
          maxLength={255}
          required
          value={values.title}
          onChange={(event) => update({ title: event.target.value })}
        />
      </div>

      <label className="flex cursor-pointer items-center gap-2 text-sm">
        <Checkbox
          checked={values.allDay}
          onChange={(event) => update({ allDay: event.target.checked })}
        />
        Cả ngày
      </label>

      <div className="flex flex-wrap gap-3">
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-start-date`}>Từ ngày</Label>
          <Input
            id={`${formId}-start-date`}
            type="date"
            required
            value={values.startDate}
            onChange={(event) => update({ startDate: event.target.value })}
          />
        </div>
        {!values.allDay && (
          <div className="flex min-w-32 flex-col gap-2">
            <Label htmlFor={`${formId}-start-time`}>Giờ bắt đầu</Label>
            <Input
              id={`${formId}-start-time`}
              type="time"
              required
              value={values.startTime}
              onChange={(event) => update({ startTime: event.target.value })}
            />
          </div>
        )}
      </div>

      <div className="flex flex-wrap gap-3">
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-end-date`}>Đến ngày</Label>
          <Input
            id={`${formId}-end-date`}
            type="date"
            required
            min={values.startDate}
            value={values.endDate}
            onChange={(event) => update({ endDate: event.target.value })}
          />
        </div>
        {!values.allDay && (
          <div className="flex min-w-32 flex-col gap-2">
            <Label htmlFor={`${formId}-end-time`}>Giờ kết thúc</Label>
            <Input
              id={`${formId}-end-time`}
              type="time"
              required
              value={values.endTime}
              onChange={(event) => update({ endTime: event.target.value })}
            />
          </div>
        )}
      </div>
      <p className="text-xs text-muted-foreground">
        {values.allDay
          ? "Ngày kết thúc tính cả ngày đó (ví dụ 18 đến 20 là ba ngày)."
          : "Sự kiện qua nửa đêm: chọn ngày kết thúc là hôm sau. Kết thúc lúc 00:00 hôm sau nghĩa là hết ngày bắt đầu."}
      </p>

      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-location`}>Địa điểm</Label>
        <Input
          id={`${formId}-location`}
          maxLength={255}
          value={values.location}
          onChange={(event) => update({ location: event.target.value })}
        />
      </div>

      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-description`}>Mô tả</Label>
        <Textarea
          id={`${formId}-description`}
          value={values.description}
          onChange={(event) => update({ description: event.target.value })}
        />
      </div>

      <ReminderNoteField
        value={values.reminderNote}
        onChange={(reminderNote) => update({ reminderNote })}
      />

      <div className="flex flex-wrap gap-3">
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-task`}>Gắn với task</Label>
          <NativeSelect
            id={`${formId}-task`}
            value={values.taskId === undefined ? "" : String(values.taskId)}
            onChange={(event) => handleTaskChange(event.target.value)}
          >
            <option value="">Không gắn task</option>
            {tasks.map((task) => (
              <option key={task.id} value={task.id}>
                {task.where ? `${task.title} (${task.where})` : task.title}
              </option>
            ))}
          </NativeSelect>
        </div>
        <div className="flex min-w-40 flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-project`}>Project</Label>
          <NativeSelect
            id={`${formId}-project`}
            value={
              values.projectId === undefined ? "" : String(values.projectId)
            }
            disabled={projectLocked}
            onChange={(event) =>
              update({
                projectId:
                  event.target.value === ""
                    ? undefined
                    : Number(event.target.value),
              })
            }
          >
            <option value="">Không thuộc Project nào</option>
            {projects.map((project) => (
              <option key={project.id} value={project.id}>
                {project.closed ? `${project.name} (đã đóng)` : project.name}
              </option>
            ))}
          </NativeSelect>
        </div>
      </div>
      {projectLocked && (
        <p className="text-xs text-muted-foreground">
          Project lấy theo task đã chọn. Sau khi lưu, sự kiện giữ Project này kể
          cả khi task đổi Project hoặc bị xóa.
        </p>
      )}

      {withReminders && (
        <ReminderDraftField
          presets={reminderPresets}
          draft={reminders.draft}
          now={reminders.now}
          emptyHint="Nhập giờ bắt đầu để có nút nhắc nhanh, hoặc tự thêm giờ nhắc bên dưới."
          onChange={reminders.setDraft}
        />
      )}

      {shownError && (
        <p role="alert" className="text-sm text-destructive">
          {shownError}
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
