import { useId, useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Textarea } from "@/components/ui/textarea"

export type WorkFormValues = {
  name: string
  description?: string
  startDate?: string
  dueDate?: string
  goalId?: number
}

/** Goal co the chon cho Project; closed = da dong (hoan thanh hoac cat di), khong dua Project dang mo vao duoc. */
export type GoalOption = { id: number; name: string; closed: boolean }

type WorkFormProps = {
  initial?: WorkFormValues
  /** Co thi hien o chon Goal (dung cho Project); khong co thi la form cua Goal. */
  goals?: GoalOption[]
  submitLabel: string
  pending: boolean
  error: string | null
  onSubmit: (values: WorkFormValues) => void
  onCancel?: () => void
}

export function WorkForm({
  initial,
  goals,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: WorkFormProps) {
  const [name, setName] = useState(initial?.name ?? "")
  const [description, setDescription] = useState(initial?.description ?? "")
  const [startDate, setStartDate] = useState(initial?.startDate ?? "")
  const [dueDate, setDueDate] = useState(initial?.dueDate ?? "")
  const [goalId, setGoalId] = useState(
    initial?.goalId === undefined ? "" : String(initial.goalId)
  )
  const [localError, setLocalError] = useState<string | null>(null)
  // Co the co nhieu form tren cung mot trang (them va sua), nen id phai khac nhau.
  const formId = useId()

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    // Chuoi ISO (YYYY-MM-DD) so sanh theo thu tu chu cai la dung thu tu ngay.
    if (startDate && dueDate && dueDate < startDate) {
      setLocalError("Ngày kết thúc phải từ ngày bắt đầu trở đi.")
      return
    }
    setLocalError(null)
    onSubmit({
      name: name.trim(),
      description: description.trim() || undefined,
      startDate: startDate || undefined,
      dueDate: dueDate || undefined,
      goalId: goalId === "" ? undefined : Number(goalId),
    })
  }

  const shownError = localError ?? error

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-3">
      <div className="flex flex-col gap-2">
        <Label htmlFor={`${formId}-name`}>Tên</Label>
        <Input
          id={`${formId}-name`}
          maxLength={150}
          required
          value={name}
          onChange={(event) => setName(event.target.value)}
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

      <div className="flex flex-wrap gap-3">
        <div className="flex flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-start`}>Ngày bắt đầu</Label>
          <Input
            id={`${formId}-start`}
            type="date"
            value={startDate}
            onChange={(event) => setStartDate(event.target.value)}
          />
        </div>
        <div className="flex flex-1 flex-col gap-2">
          <Label htmlFor={`${formId}-due`}>Ngày kết thúc</Label>
          <Input
            id={`${formId}-due`}
            type="date"
            value={dueDate}
            onChange={(event) => setDueDate(event.target.value)}
          />
        </div>
      </div>

      {goals && (
        <div className="flex flex-col gap-2">
          <Label htmlFor={`${formId}-goal`}>Goal</Label>
          <NativeSelect
            id={`${formId}-goal`}
            value={goalId}
            onChange={(event) => setGoalId(event.target.value)}
          >
            <option value="">Không thuộc Goal nào</option>
            {goals.map((goal) => (
              <option
                key={goal.id}
                value={goal.id}
                disabled={goal.closed && goal.id !== initial?.goalId}
              >
                {goal.closed ? `${goal.name} (đã đóng)` : goal.name}
              </option>
            ))}
          </NativeSelect>
        </div>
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
