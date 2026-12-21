import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { monthGrid, monthLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"

const WEEKDAY_HEADERS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"]

/** Ngay nao co su kien, ngay nao co han task (lay tu agenda cua thang dang xem). */
export type DayMarks = Map<string, { events: boolean; tasks: boolean }>

/**
 * Lich thang nho de nhay nhanh trong trang Lich (buoc 6b.2). Tuan bat dau thu Hai. Ngay va "hom nay" deu la chuoi
 * ngay theo mui gio tai khoan do may chu tra ve; khong dung dong ho trinh duyet. Cham xanh: co su kien; cham cam: co
 * han task (SRS T11), cung mau voi lich thang lon (bien --event, --task-due). Ngay trong khoang danh sach
 * dang hien duoc to nen.
 */
export function MiniMonth({
  month,
  today,
  from,
  to,
  marks,
  onPick,
  onMonth,
}: {
  /** Mot ngay bat ky trong thang can ve. */
  month: string
  today: string
  /** Khoang dang hien o danh sach ben duoi, bao gom. */
  from?: string
  to?: string
  marks: DayMarks
  onPick: (date: string) => void
  onMonth: (delta: -1 | 1) => void
}) {
  const weeks = monthGrid(month)
  const currentMonth = month.slice(0, 7)

  return (
    <Card className="w-full">
      <div className="mb-2 flex items-center justify-between">
        <Button
          size="sm"
          variant="ghost"
          aria-label="Tháng trước"
          onClick={() => onMonth(-1)}
        >
          ‹
        </Button>
        <span className="text-sm font-medium">{monthLabel(month)}</span>
        <Button
          size="sm"
          variant="ghost"
          aria-label="Tháng sau"
          onClick={() => onMonth(1)}
        >
          ›
        </Button>
      </div>
      <div className="grid grid-cols-7 gap-y-1 text-center text-xs">
        {WEEKDAY_HEADERS.map((label) => (
          <span key={label} className="text-muted-foreground">
            {label}
          </span>
        ))}
        {weeks.flat().map((date) => {
          const mark = marks.get(date)
          const inMonth = date.startsWith(currentMonth)
          const inRange =
            from !== undefined && to !== undefined && date >= from && date <= to
          const isToday = date === today
          return (
            <button
              key={date}
              type="button"
              onClick={() => onPick(date)}
              aria-label={`Xem từ ngày ${date}`}
              className={cn(
                "mx-auto flex size-8 flex-col items-center justify-center rounded-md tabular-nums hover:bg-muted pointer-coarse:size-10",
                !inMonth && "text-muted-foreground/50",
                inRange && "bg-muted/60",
                isToday && "font-semibold text-primary ring-1 ring-primary"
              )}
            >
              <span>{Number(date.slice(8))}</span>
              <span className="flex h-1 gap-0.5">
                {mark?.events && (
                  <span className="size-1 rounded-full bg-event" />
                )}
                {mark?.tasks && (
                  <span className="size-1 rounded-full bg-task-due" />
                )}
              </span>
            </button>
          )
        })}
      </div>
    </Card>
  )
}
