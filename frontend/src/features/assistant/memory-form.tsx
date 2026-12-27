import { useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { Textarea } from "@/components/ui/textarea"
import { describeApiError } from "@/lib/api/errors"

/** Gioi han cua ai.memory.content. */
const MAX_LENGTH = 1000

const MEMORY_ERRORS = {
  400: "Memory không được để trống và dài tối đa 1.000 ký tự.",
  404: "Memory này không còn tồn tại.",
}

/** Mot o de viet mot Memory: dung khi them, khi sua va khi duyet ban nhap trong cuoc tro chuyen. */
export function MemoryForm({
  initial = "",
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: {
  initial?: string
  submitLabel: string
  pending: boolean
  error: Error | null
  onSubmit: (content: string) => void
  onCancel?: () => void
}) {
  const [content, setContent] = useState(initial)

  function handleSubmit(event: FormEvent) {
    event.preventDefault()
    onSubmit(content.trim())
  }

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-2">
      <Textarea
        aria-label="Điều cần nhớ"
        placeholder="Mỗi Memory một điều, viết đủ tên người và nơi chốn."
        maxLength={MAX_LENGTH}
        required
        value={content}
        onChange={(event) => setContent(event.target.value)}
      />
      <div className="flex gap-2">
        <Button type="submit" disabled={pending || content.trim() === ""}>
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
          {describeApiError(error, MEMORY_ERRORS)}
        </p>
      )}
    </form>
  )
}
