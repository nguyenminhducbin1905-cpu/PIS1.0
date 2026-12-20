import { Button } from "@/components/ui/button"
import { cn } from "@/lib/utils"
import type { AgendaDay } from "./event-api"
import { cellEntries, cellRows, type CellEntry } from "./month-cells"
import {
  isWeekend,
  monthName,
  monthTitle,
  to12Hour,
  weekdayShort,
} from "./month-labels"

/** Mot dong trong o ngay: ca ngay la vien mau day; co gio (su kien, han task) la vach mau ben trai + gio + ten. */
function CellChip({ row }: { row: CellEntry }) {
  const title = `${row.continuesFromPreviousDay ? "→ " : ""}${row.title}`
  if (row.kind === "event" && (row.allDay || row.time === undefined)) {
    return (
      <span
        title={row.title}
        className="truncate rounded-md bg-sky-100 px-1.5 py-0.5 text-xs font-medium text-sky-800 dark:bg-sky-500/20 dark:text-sky-200"
      >
        {title}
      </span>
    )
  }
  return (
    <span
      title={row.title}
      className="flex min-w-0 items-center gap-1.5 text-xs"
    >
      <span
        className={cn(
          "h-3.5 w-[3px] shrink-0 rounded-full",
          row.kind === "event" ? "bg-sky-400" : "bg-amber-400"
        )}
      />
      {row.time && (
        <span className="shrink-0 text-[11px] text-muted-foreground tabular-nums">
          {to12Hour(row.time)}
        </span>
      )}
      <span className="truncate font-medium text-foreground/75">{title}</span>
    </span>
  )
}

/**
 * Lich thang lon cua trang Lich (buoc 6b.3, giao dien moi 21/12/2026: toi gian, mem, chu tieng Anh, gio AM/PM, tuan bat
 * dau Chu nhat). Su kien mau xanh, han task mau cam, toi da 3 dong roi "+N"; man hinh hep chi hien cham. Bam mot o thi
 * xem danh sach tu ngay do. Luoi (weeks) do trang Lich tinh va dung luon de tai du lieu, nen o nao cung co du lieu.
 */
export function MonthView({
  month,
  weeks,
  today,
  days,
  onPick,
  onMonth,
  onToday,
}: {
  /** Mot ngay bat ky trong thang can ve. */
  month: string
  /** Luoi thang (monthGrid voi tuan bat dau Chu nhat). */
  weeks: string[][]
  today: string
  /** Agenda cua cac ngay trong luoi; ngay chua tai thi o trong. */
  days: AgendaDay[]
  onPick: (date: string) => void
  onMonth: (delta: -1 | 1) => void
  onToday: () => void
}) {
  const currentMonth = month.slice(0, 7)
  const byDate = new Map(days.map((day) => [day.date, day]))
  const todayInGrid = weeks.some((week) => week.includes(today))

  return (
    // Tren man hinh rong, lich tran ra ngoai cot noi dung 3xl cua trang (toi da 6xl) de o ngay du cho; dien thoai giu nguyen.
    <div className="flex flex-col gap-3 sm:relative sm:left-1/2 sm:w-[min(calc(100vw-2rem),72rem)] sm:-translate-x-1/2">
      <div className="flex items-center justify-between gap-2">
        <h2 className="text-2xl font-semibold tracking-tight">
          {monthTitle(month)}
        </h2>
        <div className="flex items-center gap-1">
          <Button
            size="sm"
            variant="ghost"
            className="rounded-full"
            aria-label="Previous month"
            onClick={() => onMonth(-1)}
          >
            ‹
          </Button>
          <Button
            size="sm"
            variant="secondary"
            className="rounded-full"
            onClick={onToday}
          >
            Today
          </Button>
          <Button
            size="sm"
            variant="ghost"
            className="rounded-full"
            aria-label="Next month"
            onClick={() => onMonth(1)}
          >
            ›
          </Button>
        </div>
      </div>

      <div className="overflow-hidden rounded-2xl border border-border/60 bg-card shadow-sm">
        <div className="grid grid-cols-7">
          {(weeks[0] ?? []).map((date) => {
            const isTodayColumn =
              todayInGrid && weekdayShort(date) === weekdayShort(today)
            return (
              <span
                key={date}
                className={cn(
                  "py-2 text-center text-xs text-muted-foreground",
                  isWeekend(date) && "bg-muted/30",
                  isTodayColumn && "font-semibold text-foreground"
                )}
              >
                {weekdayShort(date)}
              </span>
            )
          })}
        </div>
        <div className="grid grid-cols-7">
          {weeks.flat().map((date) => {
            const day = byDate.get(date)
            const entries = day ? cellEntries(day) : []
            const rows = day ? cellRows(day) : { shown: [], hidden: 0 }
            const inMonth = date.startsWith(currentMonth)
            const isToday = date === today
            const isFirst = date.endsWith("-01")
            const hasEvents = entries.some((row) => row.kind === "event")
            const hasTasks = entries.some((row) => row.kind === "task")
            return (
              <button
                key={date}
                type="button"
                onClick={() => onPick(date)}
                aria-label={`Open the list from ${date}`}
                className={cn(
                  "flex min-h-16 min-w-0 flex-col gap-1 border-t border-l border-border/50 p-1.5 text-left transition-colors hover:bg-muted/50 sm:min-h-28 [&:nth-child(7n+1)]:border-l-0",
                  isWeekend(date) && "bg-muted/30"
                )}
              >
                <span
                  className={cn(
                    "self-end text-sm tabular-nums",
                    !inMonth && "text-muted-foreground/50"
                  )}
                >
                  {isFirst && !isToday && (
                    <span className="mr-1 hidden font-medium sm:inline">
                      {monthName(date)}
                    </span>
                  )}
                  <span
                    className={cn(
                      isToday &&
                        "inline-flex size-6 items-center justify-center rounded-full bg-primary font-semibold text-primary-foreground"
                    )}
                  >
                    {Number(date.slice(8))}
                  </span>
                </span>
                <span className="flex gap-1 self-end sm:hidden">
                  {hasEvents && (
                    <span className="size-1.5 rounded-full bg-sky-500" />
                  )}
                  {hasTasks && (
                    <span className="size-1.5 rounded-full bg-amber-500" />
                  )}
                </span>
                <span
                  className={cn(
                    "hidden min-w-0 flex-col gap-1 sm:flex",
                    !inMonth && "opacity-60"
                  )}
                >
                  {rows.shown.map((row) => (
                    <CellChip key={row.key} row={row} />
                  ))}
                  {rows.hidden > 0 && (
                    <span className="px-1 text-[11px] text-muted-foreground">
                      +{rows.hidden} more
                    </span>
                  )}
                </span>
              </button>
            )
          })}
        </div>
      </div>
      <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-muted-foreground">
        <span className="flex items-center gap-1.5">
          <span className="h-3 w-[3px] rounded-full bg-sky-400" /> Events
        </span>
        <span className="flex items-center gap-1.5">
          <span className="h-3 w-[3px] rounded-full bg-amber-400" /> Task
          deadlines
        </span>
        <span>Click a day to open its list.</span>
      </p>
    </div>
  )
}
