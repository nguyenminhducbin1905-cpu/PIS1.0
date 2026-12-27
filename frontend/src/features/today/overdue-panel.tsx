import { useEffect, useRef, useState, type KeyboardEvent } from "react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import type { TaskCommand } from "@/features/task/task-api"
import { PRIORITY_LABELS } from "@/features/task/task-labels"
import { ReschedulePanel } from "@/features/task/reschedule-panel"
import { formatDate, fromDateTimeLocalValue } from "@/lib/format"
import { lateLabel, moveDays, triage } from "./overdue-view"
import type { TodayTask } from "./today-api"
import { ParentDueNote, TodayTaskRow, type TaskActions } from "./today-task-row"
import { dueLabel, firstRows } from "./today-view"

const NOTHING: ReadonlySet<number> = new Set()

type ChoiceButton = {
  /** Phim tat, dung duoc khi con tro ban phim dang o trong khung. */
  hint: string
  label: string
  primary?: boolean
  run: () => void
}

/** Mot hang nut tren nen xanh dam, moi nut kem phim tat cua no (chi hien khi co chuot, ban phim). */
function Choices({
  title,
  choices,
  disabled,
}: {
  title?: string
  choices: ChoiceButton[]
  disabled: boolean
}) {
  return (
    <div className="flex flex-wrap items-center gap-x-1.5 gap-y-2">
      {title && (
        <span className="text-sm text-[#c9d3c4] max-sm:w-full">{title}</span>
      )}
      {choices.map(({ hint, label, primary, run }) => (
        <Button
          key={hint}
          disabled={disabled}
          onClick={run}
          className={
            primary
              ? "bg-brand-300 text-brand-950 hover:bg-brand-300/85"
              : "bg-white/12 text-white hover:bg-white/20"
          }
        >
          {label}
          <kbd
            aria-hidden
            className="font-sans text-xs font-normal opacity-70 pointer-coarse:hidden"
          >
            {hint}
          </kbd>
        </Button>
      ))}
    </div>
  )
}

/** Mot viec moi luc: chon xong viec nay thi viec sau tu hien ra. */
function OneByOne({
  items,
  actions,
  now,
  onClose,
}: {
  items: TodayTask[]
  actions: TaskActions
  /** Gio hien tai theo may chu. */
  now: string
  onClose: () => void
}) {
  const [seen, setSeen] = useState(NOTHING)
  const [skipped, setSkipped] = useState(NOTHING)
  const [picking, setPicking] = useState(false)
  const panelRef = useRef<HTMLElement>(null)
  const { current, position, total } = triage(items, seen, skipped)

  // Phim tat can con tro ban phim o trong khung. Nut vua bam bien mat hay tam khoa thi con tro roi mat: dua ve khung.
  useEffect(() => {
    if (document.activeElement === document.body) {
      panelRef.current?.focus()
    }
  }, [current, picking, actions.busy])

  function handleKeys(event: KeyboardEvent) {
    if (event.key !== "Escape") {
      return
    }
    if (picking) {
      setPicking(false)
    } else {
      onClose()
    }
  }

  if (current === null) {
    return (
      <section
        ref={panelRef}
        tabIndex={-1}
        aria-label="Xử lý việc quá hạn"
        onKeyDown={handleKeys}
        className="flex flex-wrap items-center gap-3 rounded-2xl bg-brand-950 p-4 text-white outline-none"
      >
        <p role="status" className="min-w-0 flex-1 font-medium">
          {items.length === 0
            ? "Hết việc quá hạn."
            : `Đã xem hết. Còn ${items.length} việc quá hạn để lại.`}
        </p>
        {items.length > 0 && (
          <Button
            size="sm"
            className="bg-white/12 text-white hover:bg-white/20"
            onClick={() => {
              setSeen(NOTHING)
              setSkipped(NOTHING)
            }}
          >
            Xem lại
          </Button>
        )}
        <Button
          size="sm"
          className="bg-brand-300 text-brand-950 hover:bg-brand-300/85"
          onClick={onClose}
        >
          Đóng
        </Button>
      </section>
    )
  }

  const { task } = current
  const movable = current.dueSource === "OWN"

  function run(command: TaskCommand) {
    actions.onCommand(command, task, () => {
      setSeen((ids) => new Set([...ids, task.id]))
      setPicking(false)
    })
  }

  const closing: ChoiceButton[] = [
    {
      hint: "X",
      label: "Xong",
      primary: true,
      run: () => run({ type: "status", id: task.id, status: "DONE" }),
    },
    {
      hint: "B",
      label: "Bỏ qua",
      run: () => {
        setSeen((ids) => new Set([...ids, task.id]))
        setSkipped((ids) => new Set([...ids, task.id]))
        setPicking(false)
      },
    },
    {
      hint: "H",
      label: "Hủy việc",
      run: () => run({ type: "cancel", id: task.id }),
    },
  ]
  // Han ke thua tu task cha thi khong doi o day, chi chi duong (ParentDueNote).
  const moving: ChoiceButton[] = movable
    ? [
        ...moveDays(actions.today, now, current.effectiveDueTime).map(
          (day, index) => ({
            hint: String(index + 1),
            label:
              day.date === actions.today
                ? day.label
                : `${day.label} (${formatDate(day.date).slice(0, 5)})`,
            run: () =>
              run({
                type: "reschedule",
                id: task.id,
                dueAt: fromDateTimeLocalValue(`${day.date}T${day.time}`),
              }),
          })
        ),
        {
          hint: "4",
          label: "Ngày khác",
          run: () => setPicking((open) => !open),
        },
      ]
    : []

  function handleChoiceKeys(event: KeyboardEvent) {
    handleKeys(event)
    const typing = (event.target as HTMLElement).closest("input") !== null
    if (typing || actions.busy || event.ctrlKey || event.metaKey) {
      return
    }
    const choice = [...closing, ...moving].find(
      ({ hint }) => hint === event.key.toUpperCase()
    )
    if (choice) {
      event.preventDefault()
      choice.run()
    }
  }

  return (
    <section
      ref={panelRef}
      tabIndex={-1}
      aria-label="Xử lý việc quá hạn"
      onKeyDown={handleChoiceKeys}
      className="flex flex-col gap-4 rounded-2xl bg-brand-950 p-4 text-white outline-none"
    >
      <div className="flex items-center justify-between gap-3 text-sm">
        <span className="tabular-nums">
          Quá hạn, việc {position} trên {total}
        </span>
        <Button
          size="sm"
          className="bg-transparent text-white hover:bg-white/15"
          onClick={onClose}
        >
          Thu gọn
        </Button>
      </div>
      <div aria-live="polite" className="flex flex-col gap-1.5">
        <p className="text-xl leading-snug font-semibold break-words">
          {task.title}
        </p>
        <p className="text-sm text-[#c9d3c4]">
          {[
            dueLabel(current, actions.today),
            current.effectiveDueDate &&
              lateLabel(current.effectiveDueDate, actions.today),
            current.parentTitle && `thuộc "${current.parentTitle}"`,
            task.priority !== "MEDIUM" &&
              `ưu tiên ${PRIORITY_LABELS[task.priority].toLowerCase()}`,
            task.status === "IN_PROGRESS" && `đang làm ${task.progress}%`,
            task.blocked && `đang bị chặn bởi "${task.blockedByTitle ?? "?"}"`,
          ]
            .filter(Boolean)
            .join(", ")}
        </p>
        {!movable && <ParentDueNote item={current} />}
      </div>
      <Choices choices={closing} disabled={actions.busy} />
      {moving.length > 0 && (
        <Choices
          title="Đổi hạn sang"
          choices={moving}
          disabled={actions.busy}
        />
      )}
      {picking ? (
        <div className="rounded-xl bg-card text-card-foreground">
          <ReschedulePanel
            key={task.id}
            taskId={task.id}
            currentDueAt={task.dueAt}
            pending={actions.busy}
            error={actions.rescheduleError}
            onSubmit={(value) =>
              run({ type: "reschedule", id: task.id, ...value })
            }
            onClose={() => setPicking(false)}
          />
        </div>
      ) : (
        actions.rescheduleError && (
          <p role="alert" className="text-sm text-[#ffb4ab]">
            {actions.rescheduleError}
          </p>
        )
      )}
    </section>
  )
}

/**
 * Viec qua han gom thanh mot dong (SRS T9), de khong day viec cua hom nay xuong duoi. Bam "Xử lý lần lượt" thi tung viec
 * hien ra mot, "Xem hết" thi hien danh sach nhu truoc.
 */
export function OverduePanel({
  items,
  actions,
  now,
}: {
  items: TodayTask[]
  actions: TaskActions
  now: string
}) {
  const [view, setView] = useState<"line" | "all" | "one">("line")
  const [showAll, setShowAll] = useState(false)
  // Dong khung xu ly thi con tro ban phim ve lai nut da mo no.
  const [cameBack, setCameBack] = useState(false)

  if (view === "one") {
    return (
      <OneByOne
        items={items}
        actions={actions}
        now={now}
        onClose={() => {
          setCameBack(true)
          setView("line")
        }}
      />
    )
  }
  if (items.length === 0) {
    return null
  }

  const [oldest] = items
  const { shown, hidden } = firstRows(items, showAll)
  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1 rounded-2xl bg-[#fbe3e1] py-2 pr-2 pl-4 text-sm text-[#a3261b] max-sm:gap-x-0">
        <p className="min-w-0 flex-1">
          <span className="font-semibold whitespace-nowrap">
            {items.length} việc quá hạn
          </span>
          {oldest.effectiveDueDate && (
            <span className="max-sm:hidden">
              , cũ nhất từ {formatDate(oldest.effectiveDueDate).slice(0, 5)}
            </span>
          )}
        </p>
        <Button
          size="sm"
          variant="ghost"
          className="text-[#a3261b] hover:bg-[#a3261b]/10 hover:text-[#a3261b]"
          aria-expanded={view === "all"}
          onClick={() => setView(view === "all" ? "line" : "all")}
        >
          {view === "all" ? "Thu gọn" : "Xem hết"}
        </Button>
        <Button size="sm" autoFocus={cameBack} onClick={() => setView("one")}>
          Xử lý lần lượt
        </Button>
      </div>
      {view === "all" && (
        <Card className="flex flex-col gap-1 p-2">
          <ul>
            {shown.map((item) => (
              <li key={item.task.id}>
                <TodayTaskRow item={item} actions={actions} allowReschedule />
              </li>
            ))}
          </ul>
          {hidden > 0 && (
            <Button
              size="sm"
              variant="ghost"
              className="self-start"
              onClick={() => setShowAll(true)}
            >
              Hiện thêm {hidden}
            </Button>
          )}
        </Card>
      )}
    </div>
  )
}
