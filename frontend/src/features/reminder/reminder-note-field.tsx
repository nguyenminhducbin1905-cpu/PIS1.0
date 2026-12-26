import { useId } from "react"

import { Label } from "@/components/ui/label"
import { Textarea } from "@/components/ui/textarea"

/** O Loi dan (SRS R13), dung chung cho form task va form su kien. Noi ro la chu nay se len Telegram. */
export function ReminderNoteField({
  value,
  onChange,
}: {
  value: string
  onChange: (value: string) => void
}) {
  const id = useId()
  return (
    <div className="flex flex-col gap-2">
      <Label htmlFor={id}>Lời dặn</Label>
      <Textarea
        id={id}
        aria-describedby={`${id}-hint`}
        maxLength={500}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
      <p id={`${id}-hint`} className="text-xs text-muted-foreground">
        Hiện trong tin nhắc gửi qua Telegram. Chuyện riêng thì ghi ở Mô tả.
      </p>
    </div>
  )
}
