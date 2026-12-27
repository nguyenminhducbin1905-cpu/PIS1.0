import { useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import type { Tag, TagInput } from "./tag-api"

const DEFAULT_COLOR = "#3366ff"

type TagFormProps = {
  /** Co gia tri thi la form sua, khong co thi la form them. */
  initial?: Tag
  submitLabel: string
  pending: boolean
  error: string | null
  onSubmit: (input: TagInput) => void
  onCancel?: () => void
}

export function TagForm({
  initial,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: TagFormProps) {
  const [name, setName] = useState(initial?.name ?? "")
  const [color, setColor] = useState<string | undefined>(initial?.color)

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    onSubmit({ name: name.trim(), color })
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center gap-2">
        <Input
          aria-label="Tên tag"
          placeholder="Tên tag"
          maxLength={50}
          required
          className="min-w-40 flex-1"
          value={name}
          onChange={(event) => setName(event.target.value)}
        />

        {color === undefined ? (
          <Button
            type="button"
            variant="outline"
            onClick={() => setColor(DEFAULT_COLOR)}
          >
            Chọn màu
          </Button>
        ) : (
          <>
            <input
              type="color"
              aria-label="Màu của tag"
              className="h-8 w-10 cursor-pointer rounded-lg border border-input bg-transparent p-0.5"
              value={color}
              onChange={(event) => setColor(event.target.value)}
            />
            <Button
              type="button"
              variant="ghost"
              onClick={() => setColor(undefined)}
            >
              Bỏ màu
            </Button>
          </>
        )}

        <Button type="submit" disabled={pending}>
          {pending ? "Đang lưu..." : submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" variant="ghost" onClick={onCancel}>
            Đóng
          </Button>
        )}
      </div>

      {error && (
        <p role="alert" className="text-sm text-destructive">
          {error}
        </p>
      )}
    </form>
  )
}
