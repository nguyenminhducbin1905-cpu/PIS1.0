import { useState } from "react"

import { Button } from "@/components/ui/button"
import { useProjects } from "@/features/project/project-api"
import { describeApiError } from "@/lib/api/errors"
import { addDays, dayHeading, daysInclusive, timeRangeLabel } from "@/lib/local-date"
import { cn } from "@/lib/utils"
import { useAgenda, type AgendaItem, type AgendaRange } from "./event-api"

const AGENDA_ERRORS = {
  400: "Khoảng xem không hợp lệ (tối đa 366 ngày).",
}

/** Hien mot ngay dang "16/12" de ghi khoang xem. */
function shortDate(date: string): string {
  const [, month, day] = date.split("-")
  return `${day}/${month}`
}

function AgendaEntry({
  item,
  projectName,
}: {
  item: AgendaItem
  projectName?: string
}) {
  const { event } = item
  const timing = timeRangeLabel({
    allDay: event.allDay,
    startTime: item.startTime,
    endTime: item.endTime,
    continuesFromPreviousDay: item.continuesFromPreviousDay,
    continuesToNextDay: item.continuesToNextDay,
  })

  return (
    <li className="flex gap-3">
      <span
        className={cn(
          "w-32 shrink-0 text-sm tabular-nums",
          event.allDay ? "font-medium" : "text-muted-foreground"
        )}
      >
        {timing}
      </span>
      <div className="flex min-w-0 flex-col">
        <span className="font-medium">{event.title}</span>
        {(event.location || projectName) && (
          <span className="text-xs text-muted-foreground">
            {[event.location, projectName].filter(Boolean).join(" · ")}
          </span>
        )}
      </div>
    </li>
  )
}

/**
 * Lich dang danh sach theo ngay (chi xem). Ngay va gio deu do may chu tinh theo mui gio tai khoan; giao dien chi
 * cong tru ngay bang ham thuan tren chuoi YYYY-MM-DD (lib/local-date.ts).
 */
export function AgendaPage() {
  const [range, setRange] = useState<AgendaRange>(null)
  const [showEmptyDays, setShowEmptyDays] = useState(false)
  const { data, isPending, isError, error, isFetching } = useAgenda(range)
  const { data: projects } = useProjects()

  const projectNames = new Map(
    (projects ?? []).map((project) => [project.id, project.name])
  )

  function shift(direction: -1 | 1) {
    if (!data) {
      return
    }
    const span = daysInclusive(data.from, data.to)
    setRange(
      direction === -1
        ? { from: addDays(data.from, -span), to: addDays(data.from, -1) }
        : { from: addDays(data.to, 1), to: addDays(data.to, span) }
    )
  }

  // Ngay hom nay luon hien (ke ca khi trong) de biet minh dang o dau.
  const visibleDays = (data?.days ?? []).filter(
    (day) => showEmptyDays || day.items.length > 0 || day.date === data?.today
  )
  const hasEvents = (data?.days ?? []).some((day) => day.items.length > 0)

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h1 className="text-lg font-medium">Lịch</h1>
        {data && (
          <span className="text-xs text-muted-foreground">
            Giờ theo múi {data.timezone}
          </span>
        )}
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <Button
          size="sm"
          variant="outline"
          disabled={!data}
          onClick={() => shift(-1)}
        >
          ← Trước
        </Button>
        <Button
          size="sm"
          variant="outline"
          disabled={range === null}
          onClick={() => setRange(null)}
        >
          Hôm nay
        </Button>
        <Button
          size="sm"
          variant="outline"
          disabled={!data}
          onClick={() => shift(1)}
        >
          Sau →
        </Button>
        {data && (
          <span
            className={cn(
              "text-sm text-muted-foreground",
              isFetching && "opacity-60"
            )}
          >
            {shortDate(data.from)} – {shortDate(data.to)}
          </span>
        )}
        <label className="ml-auto flex items-center gap-2 text-sm">
          <input
            type="checkbox"
            className="size-4 accent-primary"
            checked={showEmptyDays}
            onChange={(event) => setShowEmptyDays(event.target.checked)}
          />
          Hiện cả ngày trống
        </label>
      </div>

      {isPending && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(error, AGENDA_ERRORS)}
        </p>
      )}

      {data && !hasEvents && (
        <p className="text-sm text-muted-foreground">
          Không có sự kiện nào trong khoảng này.
        </p>
      )}

      {visibleDays.length > 0 && (
        <ol className="flex flex-col gap-4">
          {visibleDays.map((day) => {
            const isToday = day.date === data?.today
            return (
              <li key={day.date} className="flex flex-col gap-2">
                <h2
                  className={cn(
                    "flex items-center gap-2 border-b pb-1 text-sm font-medium",
                    isToday && "text-primary"
                  )}
                >
                  {dayHeading(day.date)}
                  {isToday && (
                    <span className="rounded-full bg-primary/10 px-2 py-0.5 text-xs">
                      Hôm nay
                    </span>
                  )}
                </h2>
                {day.items.length === 0 ? (
                  <p className="text-xs text-muted-foreground">
                    Không có sự kiện.
                  </p>
                ) : (
                  <ul className="flex flex-col gap-2">
                    {day.items.map((item) => (
                      <AgendaEntry
                        key={item.event.id}
                        item={item}
                        projectName={
                          item.event.projectId === undefined
                            ? undefined
                            : projectNames.get(item.event.projectId)
                        }
                      />
                    ))}
                  </ul>
                )}
              </li>
            )
          })}
        </ol>
      )}
    </div>
  )
}
