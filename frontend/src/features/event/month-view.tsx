import { Button } from "@/components/ui/button"
import { monthGrid, monthLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"
import type { AgendaDay } from "./event-api"
import { cellEntries, cellRows } from "./month-cells"

const WEEKDAY_HEADERS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"]

/**
 * Lich thang lon cua trang Lich (buoc 6b.3): luoi 7 cot, tuan bat dau thu Hai, moi o la mot ngay voi su kien (xanh)
 * va han task (cam), toi da 3 dong roi "+N". Man hinh hep chi hien cham. Bam mot o thi xem danh sach tu ngay do. Du
 * lieu la agenda cua cac ngay trong luoi (cung API voi danh sach), ngay theo mui gio tai khoan do may chu tra ve.
 */
export function MonthView({
  month,
  today,
  days,
  onPick,
  onMonth,
  onToday,
}: {
  /** Mot ngay bat ky trong thang can ve. */
  month: string
  today: string
  /** Agenda cua cac ngay trong luoi; ngay chua tai thi o trong. */
  days: AgendaDay[]
  onPick: (date: string) => void
  onMonth: (delta: -1 | 1) => void
  onToday: () => void
}) {
  const weeks = monthGrid(month)
  const currentMonth = month.slice(0, 7)
  const byDate = new Map(days.map((day) => [day.date, day]))

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center gap-2">
        <Button
          size="sm"
          variant="outline"
          aria-label="Tháng trước"
          onClick={() => onMonth(-1)}
        >
          ‹
        </Button>
        <Button size="sm" variant="outline" onClick={onToday}>
          Hôm nay
        </Button>
        <Button
          size="sm"
          variant="outline"
          aria-label="Tháng sau"
          onClick={() => onMonth(1)}
        >
          ›
        </Button>
        <span className="text-sm font-medium">{monthLabel(month)}</span>
      </div>

      <div className="grid grid-cols-7 border-t border-l text-xs">
        {WEEKDAY_HEADERS.map((label) => (
          <span
            key={label}
            className="border-r border-b py-1 text-center font-medium text-muted-foreground"
          >
            {label}
          </span>
        ))}
        {weeks.flat().map((date) => {
          const day = byDate.get(date)
          const entries = day ? cellEntries(day) : []
          const rows = day ? cellRows(day) : { shown: [], hidden: 0 }
          const inMonth = date.startsWith(currentMonth)
          const isToday = date === today
          const hasEvents = entries.some((row) => row.kind === "event")
          const hasTasks = entries.some((row) => row.kind === "task")
          return (
            <button
              key={date}
              type="button"
              onClick={() => onPick(date)}
              aria-label={`Xem từ ngày ${date}`}
              className={cn(
                "flex min-h-14 min-w-0 flex-col gap-0.5 border-r border-b p-1 text-left hover:bg-muted/60 sm:min-h-24",
                !inMonth && "bg-muted/30 text-muted-foreground"
              )}
            >
              <span
                className={cn(
                  "self-start rounded-full px-1.5 tabular-nums",
                  isToday && "bg-primary font-semibold text-primary-foreground"
                )}
              >
                {Number(date.slice(8))}
              </span>
              <span className="flex gap-0.5 sm:hidden">
                {hasEvents && (
                  <span className="size-1.5 rounded-full bg-sky-500" />
                )}
                {hasTasks && (
                  <span className="size-1.5 rounded-full bg-amber-500" />
                )}
              </span>
              <span className="hidden min-w-0 flex-col gap-0.5 sm:flex">
                {rows.shown.map((row) => (
                  <span
                    key={row.key}
                    title={row.title}
                    className={cn(
                      "truncate rounded px-1",
                      row.kind === "event" &&
                        (row.allDay
                          ? "bg-sky-500/15 text-sky-800 dark:text-sky-300"
                          : "text-sky-800 dark:text-sky-300"),
                      row.kind === "task" &&
                        "text-amber-800 dark:text-amber-300"
                    )}
                  >
                    {row.kind === "task" ? "◦ " : ""}
                    {row.continuesFromPreviousDay ? "→ " : ""}
                    {row.time ? `${row.time} ` : ""}
                    {row.title}
                  </span>
                ))}
                {rows.hidden > 0 && (
                  <span className="px-1 text-muted-foreground">
                    +{rows.hidden}
                  </span>
                )}
              </span>
            </button>
          )
        })}
      </div>
      <p className="text-xs text-muted-foreground">
        <span className="text-sky-700 dark:text-sky-300">Xanh</span>: sự kiện;{" "}
        <span className="text-amber-700 dark:text-amber-300">◦ cam</span>: hạn
        task. Bấm một ngày để xem danh sách từ ngày đó.
      </p>
    </div>
  )
}
