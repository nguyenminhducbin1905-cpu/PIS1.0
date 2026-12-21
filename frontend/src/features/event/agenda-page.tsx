import { useState } from "react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { Pill } from "@/components/ui/pill"
import { useProjects } from "@/features/project/project-api"
import { countRemindersOf } from "@/features/reminder/reminder-api"
import { useReminderRetry } from "@/features/reminder/reminder-hooks"
import { ReminderManager } from "@/features/reminder/reminder-manager"
import { eventPresets } from "@/features/reminder/reminder-presets"
import { ReminderRetryNotice } from "@/features/reminder/reminder-retry-notice"
import { useTaskCommand, useTasks } from "@/features/task/task-api"
import { isOpenStatus } from "@/features/task/task-labels"
import { TodayTaskRow, type TaskActions } from "@/features/today/today-task-row"
import { TASK_COMMAND_ERRORS } from "@/features/today/today-view"
import { describeApiError } from "@/lib/api/errors"
import {
  addDays,
  addMonths,
  dayHeading,
  daysInclusive,
  monthGrid,
  monthStart,
  timeRangeLabel,
} from "@/lib/local-date"
import { cn } from "@/lib/utils"
import {
  useAgenda,
  useCreateEvent,
  useDeleteEvent,
  useUpdateEvent,
  type AgendaItem,
  type AgendaRange,
  type CalendarEvent,
} from "./event-api"
import {
  EventForm,
  type EventProjectOption,
  type EventTaskOption,
} from "./event-form"
import { emptyEventValues, valuesFromEvent } from "./event-values"
import { CalendarLegend } from "./calendar-legend"
import { MiniMonth, type DayMarks } from "./mini-month"
import { MonthView } from "./month-view"

const AGENDA_ERRORS = {
  400: "Khoảng xem không hợp lệ (tối đa 366 ngày).",
}

const EVENT_ERRORS = {
  400: "Dữ liệu không hợp lệ: giờ kết thúc trước giờ bắt đầu, thiếu giờ, Project hoặc task không tồn tại, hoặc Project khác Project của task.",
  404: "Sự kiện không còn tồn tại.",
}

/** Panel dang mo: tao moi, hoac sua mot su kien ngay duoi lan xuat hien duoc bam (su kien nhieu ngay hien nhieu lan). */
type Panel =
  { kind: "create" } | { kind: "edit"; eventId: number; date: string }

/** Hien mot ngay dang "16/12" de ghi khoang xem. */
function shortDate(date: string): string {
  const [, month, day] = date.split("-")
  return `${day}/${month}`
}

function AgendaEntry({
  item,
  projectName,
  busy,
  onEdit,
  onDelete,
}: {
  item: AgendaItem
  projectName?: string
  busy: boolean
  onEdit: () => void
  onDelete: () => void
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
    <div className="flex flex-wrap items-start gap-3">
      <span
        className={cn(
          "w-full shrink-0 text-sm tabular-nums sm:w-32",
          event.allDay ? "font-medium" : "text-muted-foreground"
        )}
      >
        {timing}
      </span>
      <div className="flex min-w-0 flex-1 flex-col">
        <span className="font-medium">{event.title}</span>
        {(event.location || projectName) && (
          <span className="text-xs text-muted-foreground">
            {[event.location, projectName].filter(Boolean).join(" · ")}
          </span>
        )}
      </div>
      <div className="flex items-center gap-1">
        <Button size="sm" variant="ghost" disabled={busy} onClick={onEdit}>
          Sửa
        </Button>
        <Button size="sm" variant="ghost" disabled={busy} onClick={onDelete}>
          Xóa
        </Button>
      </div>
    </div>
  )
}

/**
 * Lich dang danh sach theo ngay. Ngay va gio deu do may chu tinh theo mui gio tai khoan; giao dien chi cong tru
 * ngay bang ham thuan tren chuoi YYYY-MM-DD (lib/local-date.ts).
 */
export function AgendaPage() {
  const [range, setRange] = useState<AgendaRange>(null)
  const [showEmptyDays, setShowEmptyDays] = useState(false)
  // Danh sach theo ngay (mac dinh) hoac lich thang lon (6b.3).
  const [view, setView] = useState<"list" | "month">("list")
  const [panel, setPanel] = useState<Panel | null>(null)
  const { data, isPending, isError, error, isFetching } = useAgenda(range)
  // Thang cua lich nho (6b.2): null = theo ngay dau cua danh sach; bam mui ten thang thi giu thang da chon.
  const [pickedMonth, setPickedMonth] = useState<string | null>(null)
  const month = pickedMonth ?? (data ? monthStart(data.from) : null)
  // Ca hai lich tuan bat dau thu Hai: tai du lieu theo dung luoi dang hien de o nao cung co du lieu.
  const monthWeeks = month ? monthGrid(month) : null
  const { data: monthAgenda } = useAgenda(
    monthWeeks
      ? { from: monthWeeks[0][0], to: monthWeeks[monthWeeks.length - 1][6] }
      : null,
    monthWeeks !== null
  )
  const { data: projects } = useProjects()
  const { data: tasks } = useTasks("all")
  const createEvent = useCreateEvent()
  const updateEvent = useUpdateEvent()
  const deleteEvent = useDeleteEvent()
  const reminderRetry = useReminderRetry()
  const command = useTaskCommand()

  const projectOptions: EventProjectOption[] = (projects ?? []).map(
    (project) => ({
      id: project.id,
      name: project.name,
      closed: project.status !== "ACTIVE",
    })
  )
  const projectNames = new Map(
    projectOptions.map((project) => [project.id, project.name])
  )

  /** Task dang mo (tu moi Project va Inbox), giu task dang gan du da dong de form hien dung gia tri. */
  function taskOptionsFor(currentTaskId?: number): EventTaskOption[] {
    return (tasks ?? [])
      .filter((task) => isOpenStatus(task.status) || task.id === currentTaskId)
      .map((task) => ({
        id: task.id,
        title: task.title,
        projectId: task.projectId,
        where:
          task.projectId === undefined
            ? "Inbox"
            : (projectNames.get(task.projectId) ?? ""),
      }))
  }

  function openPanel(next: Panel | null) {
    createEvent.reset()
    updateEvent.reset()
    setPanel(next)
  }

  /** Cau ve nhac se xoa theo; doc so nhac truc tiep tu may chu, khong doc duoc thi noi chung. */
  async function reminderSentence(event: CalendarEvent) {
    try {
      const count = await countRemindersOf({ kind: "event", id: event.id })
      return count > 0
        ? `${count} nhắc việc của sự kiện cũng bị xóa theo. `
        : ""
    } catch {
      return "Nhắc việc gắn với sự kiện này (nếu có) cũng bị xóa theo. "
    }
  }

  async function handleDelete(event: CalendarEvent) {
    const reminders = await reminderSentence(event)
    const confirmed = window.confirm(
      `Xóa sự kiện "${event.title}"? ${reminders}Việc này không hoàn tác được.`
    )
    if (confirmed) {
      deleteEvent.mutate(event.id, {
        onSuccess: () => {
          if (panel?.kind === "edit" && panel.eventId === event.id) {
            setPanel(null)
          }
        },
      })
    }
  }

  function shift(direction: -1 | 1) {
    if (!data) {
      return
    }
    const span = daysInclusive(data.from, data.to)
    setPickedMonth(null)
    setRange(
      direction === -1
        ? { from: addDays(data.from, -span), to: addDays(data.from, -1) }
        : { from: addDays(data.to, 1), to: addDays(data.to, span) }
    )
  }

  /** Bam mot ngay o lich nho: danh sach hien tu ngay do, giu nguyen so ngay dang xem. */
  function pickDate(date: string) {
    const span = data ? daysInclusive(data.from, data.to) : 31
    setPickedMonth(null)
    setRange({ from: date, to: addDays(date, span - 1) })
  }

  const marks: DayMarks = new Map(
    (monthAgenda?.days ?? []).map((day) => [
      day.date,
      { events: day.items.length > 0, tasks: day.tasks.length > 0 },
    ])
  )

  // Ngay hom nay luon hien (ke ca khi trong) de biet minh dang o dau; ngay chi co han task cung hien (T11).
  const visibleDays = (data?.days ?? []).filter(
    (day) =>
      showEmptyDays ||
      day.items.length > 0 ||
      day.tasks.length > 0 ||
      day.date === data?.today
  )
  const hasContent = (data?.days ?? []).some(
    (day) => day.items.length > 0 || day.tasks.length > 0
  )
  const busy = deleteEvent.isPending
  // Han task tren Lich (T11): chi co nut Xong, khong Doi han (Doi han o trang Hom nay va trang Task).
  const taskActions: TaskActions = {
    today: data?.today ?? "",
    dueStyle: "time",
    busy: command.isPending,
    reschedulingId: null,
    rescheduleError: null,
    onCommand: (next) => command.mutate(next),
    onToggleReschedule: () => {},
  }

  function renderEditPanel(event: CalendarEvent) {
    return (
      <div className="flex flex-col gap-3 rounded-lg border p-3">
        <EventForm
          initial={valuesFromEvent(event)}
          projects={projectOptions}
          tasks={taskOptionsFor(event.taskId)}
          submitLabel="Lưu"
          pending={updateEvent.isPending}
          error={
            updateEvent.isError
              ? describeApiError(updateEvent.error, EVENT_ERRORS)
              : null
          }
          onSubmit={(input) =>
            updateEvent.mutate(
              { id: event.id, input },
              { onSuccess: () => setPanel(null) }
            )
          }
          onCancel={() => openPanel(null)}
        />
        <ReminderManager
          target={{ kind: "event", id: event.id }}
          presets={eventPresets({
            allDay: event.allDay,
            startDate: event.startDate,
            startTime: event.startTime,
          })}
        />
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div className="flex flex-col gap-1">
          <h1 className="text-2xl font-semibold tracking-tight">Lịch</h1>
          {data && (
            <span className="text-xs text-muted-foreground">
              Giờ theo múi {data.timezone}
            </span>
          )}
        </div>
        <div className="flex items-center gap-1 rounded-full bg-card p-1 shadow-[0_1px_2px_rgb(0_0_0/0.04)] ring-1 ring-black/[0.04]">
          <Button
            size="sm"
            variant={view === "list" ? "default" : "ghost"}
            aria-pressed={view === "list"}
            onClick={() => setView("list")}
          >
            Danh sách
          </Button>
          <Button
            size="sm"
            variant={view === "month" ? "default" : "ghost"}
            aria-pressed={view === "month"}
            onClick={() => setView("month")}
          >
            Tháng
          </Button>
        </div>
      </div>

      {reminderRetry.retry && (
        <ReminderRetryNotice
          retry={reminderRetry.retry}
          onChange={reminderRetry.setRetry}
        />
      )}

      {data && (
        <CreatePanel
          title="Thêm sự kiện"
          open={panel?.kind === "create"}
          onOpenChange={(open) => openPanel(open ? { kind: "create" } : null)}
        >
          {panel?.kind === "create" && (
            <EventForm
              initial={emptyEventValues(data.today)}
              projects={projectOptions}
              tasks={taskOptionsFor()}
              withReminders
              submitLabel="Thêm sự kiện"
              pending={createEvent.isPending}
              error={
                createEvent.isError
                  ? describeApiError(createEvent.error, EVENT_ERRORS)
                  : null
              }
              onSubmit={(input, reminders) =>
                createEvent.mutate(input, {
                  onSuccess: (created) => {
                    setPanel(null)
                    void reminderRetry.addReminders(
                      { kind: "event", id: created.id },
                      created.title,
                      reminders
                    )
                  },
                })
              }
              onCancel={() => openPanel(null)}
            />
          )}
        </CreatePanel>
      )}

      {deleteEvent.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(deleteEvent.error, EVENT_ERRORS)}
        </p>
      )}
      {isPending && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(error, AGENDA_ERRORS)}
        </p>
      )}

      {command.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(command.error, TASK_COMMAND_ERRORS)}
        </p>
      )}

      {view === "month" && data && month && (
        <MonthView
          month={month}
          weeks={monthWeeks ?? []}
          today={data.today}
          days={monthAgenda?.days ?? []}
          onPick={(date) => {
            pickDate(date)
            setView("list")
          }}
          onMonth={(delta) => setPickedMonth(addMonths(month, delta))}
          onToday={() => {
            setPickedMonth(null)
            setRange(null)
          }}
        />
      )}

      {view === "list" && (
        <div className="grid items-start gap-4 lg:grid-cols-[18rem_minmax(0,1fr)]">
          <div className="flex flex-col gap-3 lg:sticky lg:top-4">
            {data && month && (
              <MiniMonth
                month={month}
                today={data.today}
                from={data.from}
                to={data.to}
                marks={marks}
                onPick={pickDate}
                onMonth={(delta) => setPickedMonth(addMonths(month, delta))}
              />
            )}
            <CalendarLegend />
          </div>
          <div className="flex min-w-0 flex-col gap-4">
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
                onClick={() => {
                  setPickedMonth(null)
                  setRange(null)
                }}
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

            {data && !hasContent && (
              <p className="text-sm text-muted-foreground">
                Không có sự kiện hay hạn task nào trong khoảng này.
              </p>
            )}

            {visibleDays.length > 0 && (
              <ol className="flex flex-col gap-3">
                {visibleDays.map((day) => {
                  const isToday = day.date === data?.today
                  return (
                    <li key={day.date}>
                      <Card
                        className={cn(
                          "flex flex-col gap-3",
                          isToday && "ring-2 ring-brand-300"
                        )}
                      >
                        <h2 className="flex items-center gap-2 text-sm font-semibold">
                          {dayHeading(day.date)}
                          {isToday && <Pill tone="brand">Hôm nay</Pill>}
                        </h2>
                        {day.items.length === 0 && day.tasks.length === 0 && (
                          <p className="text-xs text-muted-foreground">
                            Không có sự kiện hay hạn task.
                          </p>
                        )}
                        {day.items.length > 0 && (
                          <ul className="flex flex-col gap-2">
                            {day.items.map((item) => (
                              <li
                                key={item.event.id}
                                className="flex flex-col gap-2"
                              >
                                <AgendaEntry
                                  item={item}
                                  projectName={
                                    item.event.projectId === undefined
                                      ? undefined
                                      : projectNames.get(item.event.projectId)
                                  }
                                  busy={busy}
                                  onEdit={() =>
                                    openPanel({
                                      kind: "edit",
                                      eventId: item.event.id,
                                      date: day.date,
                                    })
                                  }
                                  onDelete={() => void handleDelete(item.event)}
                                />
                                {day.tasks
                                  .filter(
                                    (due) => due.eventId === item.event.id
                                  )
                                  .map((due) => (
                                    <div
                                      key={due.task.task.id}
                                      className="ml-4 border-l pl-3 sm:ml-35"
                                    >
                                      <TodayTaskRow
                                        item={due.task}
                                        actions={taskActions}
                                      />
                                    </div>
                                  ))}
                                {panel?.kind === "edit" &&
                                  panel.eventId === item.event.id &&
                                  panel.date === day.date &&
                                  renderEditPanel(item.event)}
                              </li>
                            ))}
                          </ul>
                        )}
                        {day.tasks.some((due) => due.eventId === undefined) && (
                          <div className="flex flex-col gap-2">
                            <h3 className="text-xs font-medium text-muted-foreground">
                              Hạn trong ngày
                            </h3>
                            <ul className="flex flex-col divide-y">
                              {day.tasks
                                .filter((due) => due.eventId === undefined)
                                .map((due) => (
                                  <li
                                    key={due.task.task.id}
                                    className="py-3 first:pt-0 last:pb-0"
                                  >
                                    <TodayTaskRow
                                      item={due.task}
                                      actions={taskActions}
                                    />
                                  </li>
                                ))}
                            </ul>
                          </div>
                        )}
                      </Card>
                    </li>
                  )
                })}
              </ol>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
