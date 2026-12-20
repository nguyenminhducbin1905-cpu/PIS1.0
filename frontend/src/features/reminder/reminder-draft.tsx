import { useId, useState } from "react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import {
  isPast,
  momentLabel,
  type LocalMoment,
  type ReminderDraft,
  type ReminderPreset,
} from "./reminder-presets"

/** Them mot gio nhac tu nhap: o ngay, o gio va nut Them. Dung chung cho form tao va panel nhac viec. */
export function CustomMomentInput({
  now,
  disabled,
  addLabel,
  onAdd,
}: {
  now: LocalMoment | undefined
  disabled?: boolean
  addLabel: string
  onAdd: (at: LocalMoment) => void
}) {
  const [date, setDate] = useState("")
  const [time, setTime] = useState("07:00")
  const [problem, setProblem] = useState<string | null>(null)
  const id = useId()

  function handleAdd() {
    if (date === "" || time === "") {
      setProblem("Cần chọn ngày và giờ nhắc.")
      return
    }
    const at = { date, time }
    if (now && isPast(at, now)) {
      setProblem("Giờ nhắc đã qua.")
      return
    }
    setProblem(null)
    onAdd(at)
  }

  return (
    <div className="flex flex-col gap-1">
      <div className="flex flex-wrap items-center gap-2">
        <Input
          aria-label="Ngày nhắc"
          id={`${id}-date`}
          type="date"
          className="h-7 w-40"
          min={now?.date}
          value={date}
          onChange={(event) => {
            setDate(event.target.value)
            setProblem(null)
          }}
        />
        <Input
          aria-label="Giờ nhắc"
          id={`${id}-time`}
          type="time"
          className="h-7 w-28"
          value={time}
          onChange={(event) => {
            setTime(event.target.value)
            setProblem(null)
          }}
        />
        <Button
          type="button"
          size="sm"
          variant="outline"
          disabled={disabled}
          onClick={handleAdd}
        >
          {addLabel}
        </Button>
      </div>
      {problem && <p className="text-xs text-destructive">{problem}</p>}
    </div>
  )
}

/**
 * Khoi "Nhac viec" trong form TAO: bat tat nut chon nhanh va them gio tu nhap. Nut da qua gio (theo gio may chu) bi
 * tat. Nhac chi duoc tao sau khi task/su kien luu xong.
 */
export function ReminderDraftField({
  presets,
  draft,
  now,
  emptyHint,
  onChange,
}: {
  presets: ReminderPreset[]
  draft: ReminderDraft
  now: LocalMoment | undefined
  /** Cau goi y khi chua co nut chon nhanh nao (vi du task chua co han). */
  emptyHint: string
  onChange: (draft: ReminderDraft) => void
}) {
  function togglePreset(key: string) {
    onChange({
      ...draft,
      presetKeys: draft.presetKeys.includes(key)
        ? draft.presetKeys.filter((other) => other !== key)
        : [...draft.presetKeys, key],
    })
  }

  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-2 text-sm font-medium">Nhắc việc</legend>
      {presets.length === 0 ? (
        <p className="text-xs text-muted-foreground">{emptyHint}</p>
      ) : (
        <div className="flex flex-wrap gap-x-4 gap-y-2">
          {presets.map((preset) => {
            const past = now !== undefined && isPast(preset.at, now)
            return (
              <label
                key={preset.key}
                className="flex items-center gap-2 text-sm"
                title={momentLabel(preset.at)}
              >
                <input
                  type="checkbox"
                  className="size-4 accent-primary"
                  disabled={past}
                  checked={!past && draft.presetKeys.includes(preset.key)}
                  onChange={() => togglePreset(preset.key)}
                />
                <span className={past ? "text-muted-foreground" : undefined}>
                  {preset.label}
                  {past ? " (đã qua)" : ""}
                </span>
              </label>
            )
          })}
        </div>
      )}

      {draft.custom.length > 0 && (
        <ul className="flex flex-wrap gap-2">
          {draft.custom.map((at, index) => (
            <li
              key={`${at.date}-${at.time}-${index}`}
              className="flex items-center gap-1 rounded-full bg-muted py-0.5 pr-1 pl-2 text-xs"
            >
              {momentLabel(at)}
              <Button
                type="button"
                size="xs"
                variant="ghost"
                aria-label={`Bỏ nhắc ${momentLabel(at)}`}
                onClick={() =>
                  onChange({
                    ...draft,
                    custom: draft.custom.filter((_, other) => other !== index),
                  })
                }
              >
                ×
              </Button>
            </li>
          ))}
        </ul>
      )}

      <CustomMomentInput
        now={now}
        addLabel="Thêm giờ khác"
        onAdd={(at) => onChange({ ...draft, custom: [...draft.custom, at] })}
      />
      <p className="text-xs text-muted-foreground">
        Giờ theo múi giờ tài khoản. Nhắc được tạo ngay sau khi lưu.
      </p>
    </fieldset>
  )
}
