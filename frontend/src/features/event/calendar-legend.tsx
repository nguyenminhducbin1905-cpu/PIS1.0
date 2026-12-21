/** Chu thich mau cua lich (lich nho va lich thang dung chung): su kien mau xanh, han task mau cam. */
export function CalendarLegend({ hint }: { hint?: string }) {
  return (
    <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-muted-foreground">
      <span className="flex items-center gap-1.5">
        <span className="h-3 w-[3px] rounded-full bg-event" /> Sự kiện
      </span>
      <span className="flex items-center gap-1.5">
        <span className="h-3 w-[3px] rounded-full bg-task-due" /> Hạn task
      </span>
      {hint && <span>{hint}</span>}
    </p>
  )
}
