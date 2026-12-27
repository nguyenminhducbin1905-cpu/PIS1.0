import { useId, type ReactNode } from "react"
import { useLocation } from "react-router"
import { ListFilter, X } from "lucide-react"

import type { FocusOnArrival } from "@/components/layout/shortcuts"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { NativeSelect } from "@/components/ui/native-select"
import { Popover } from "@/components/ui/popover"
import { parseChoice } from "@/lib/url-filter"
import {
  DUE_FILTERS,
  isFiltering,
  NO_FILTER,
  STATUS_FILTERS,
  type DueFilter,
  type StatusFilter,
  type TaskFilter,
} from "./task-filter"
import type { TagOption } from "./task-form"
import { PRIORITIES, PRIORITY_LABELS, TASK_STATUS_LABELS } from "./task-labels"
import type { TaskFilterChoices } from "./use-task-filter"

const STATUS_LABELS: Record<StatusFilter, string> = {
  open: "Đang mở",
  all: "Mọi trạng thái",
  ...TASK_STATUS_LABELS,
}

const DUE_LABELS: Record<DueFilter, string> = {
  overdue: "Quá hạn",
  today: "Hạn hôm nay",
  week: "Hạn 7 ngày tới",
  none: "Không có hạn",
}

/** O Xem: moi task, Inbox, hoac mot Project. */
export type ScopeChoice = {
  value: string
  options: { value: string; label: string }[]
  onChange: (value: string) => void
}

/** Lua chon mac dinh cua o Xem, khong tinh la dang loc. */
export const SCOPE_ALL = "all"

function Field({
  label,
  value,
  onChange,
  children,
}: {
  label: string
  value: string | number
  onChange: (value: string) => void
  children: ReactNode
}) {
  const id = useId()
  return (
    <div className="grid grid-cols-[6rem_minmax(0,1fr)] items-center gap-2">
      <Label htmlFor={id} className="font-normal">
        {label}
      </Label>
      <NativeSelect
        id={id}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      >
        {children}
      </NativeSelect>
    </div>
  )
}

/** Mot dieu kien dang loc: nhin la biet dang loc gi, bam la bo rieng dieu kien do. */
function Chip({ label, onClear }: { label: string; onClear: () => void }) {
  return (
    <Button
      variant="secondary"
      size="sm"
      aria-label={`Bỏ lọc: ${label}`}
      onClick={onClear}
    >
      {label}
      <X aria-hidden />
    </Button>
  )
}

/**
 * O tim va nut Loc cua trang Task (SRS R15). Nam o chon (Xem, trang thai, han, uu tien, tag) nam trong mot hop; dang
 * loc gi thi hien thanh nhan ngay duoi o tim, nen gap hop lai van biet.
 */
export function TaskFilterBar({
  filter,
  tags,
  scope,
  summary,
  onSearch,
  onChoose,
}: {
  filter: TaskFilter
  tags: TagOption[]
  scope: ScopeChoice
  /** Dong ket qua (filterSummary); rong thi khong hien. */
  summary: string
  onSearch: (search: string) => void
  onChoose: (patch: Partial<TaskFilterChoices>) => void
}) {
  const { state } = useLocation()
  const tag = tags.find((one) => one.id === filter.tagId)
  const chips: { label: string; onClear: () => void }[] = []
  if (scope.value !== SCOPE_ALL) {
    chips.push({
      label:
        scope.options.find((option) => option.value === scope.value)?.label ??
        scope.value,
      onClear: () => scope.onChange(SCOPE_ALL),
    })
  }
  if (filter.status !== NO_FILTER.status) {
    chips.push({
      label: STATUS_LABELS[filter.status],
      onClear: () => onChoose({ status: NO_FILTER.status }),
    })
  }
  if (filter.due !== null) {
    chips.push({
      label: DUE_LABELS[filter.due],
      onClear: () => onChoose({ due: null }),
    })
  }
  if (filter.priority !== null) {
    chips.push({
      label: `Ưu tiên ${PRIORITY_LABELS[filter.priority].toLowerCase()}`,
      onClear: () => onChoose({ priority: null }),
    })
  }
  if (tag) {
    chips.push({
      label: `Tag ${tag.name}`,
      onClear: () => onChoose({ tagId: null }),
    })
  }

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center gap-2">
        <Input
          type="search"
          data-hotkey="search"
          aria-label="Tìm task"
          placeholder="Tìm trong tiêu đề và mô tả..."
          autoFocus={(state as FocusOnArrival | null)?.focus === "search"}
          value={filter.search}
          onChange={(event) => onSearch(event.target.value)}
          className="bg-card"
        />
        <Popover
          title="Lọc"
          trigger={
            <Button variant="outline" className="bg-card">
              <ListFilter aria-hidden />
              Lọc
              {chips.length > 0 && (
                <span
                  aria-label={`${chips.length} điều kiện`}
                  className="rounded-full bg-accent px-1.5 text-xs text-accent-foreground tabular-nums"
                >
                  {chips.length}
                </span>
              )}
            </Button>
          }
        >
          <Field label="Xem" value={scope.value} onChange={scope.onChange}>
            {scope.options.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </Field>
          <Field
            label="Trạng thái"
            value={filter.status}
            onChange={(value) =>
              onChoose({
                status: parseChoice(value, STATUS_FILTERS) ?? NO_FILTER.status,
              })
            }
          >
            {STATUS_FILTERS.map((status) => (
              <option key={status} value={status}>
                {STATUS_LABELS[status]}
              </option>
            ))}
          </Field>
          <Field
            label="Hạn"
            value={filter.due ?? ""}
            onChange={(value) =>
              onChoose({ due: parseChoice(value, DUE_FILTERS) })
            }
          >
            <option value="">Mọi hạn</option>
            {DUE_FILTERS.map((due) => (
              <option key={due} value={due}>
                {DUE_LABELS[due]}
              </option>
            ))}
          </Field>
          <Field
            label="Ưu tiên"
            value={filter.priority ?? ""}
            onChange={(value) =>
              onChoose({ priority: parseChoice(value, PRIORITIES) })
            }
          >
            <option value="">Mọi ưu tiên</option>
            {PRIORITIES.map((priority) => (
              <option key={priority} value={priority}>
                {PRIORITY_LABELS[priority]}
              </option>
            ))}
          </Field>
          <Field
            label="Tag"
            value={filter.tagId ?? ""}
            onChange={(value) =>
              onChoose({ tagId: value === "" ? null : Number(value) })
            }
          >
            <option value="">Mọi tag</option>
            {tags.map((one) => (
              <option key={one.id} value={one.id}>
                {one.name}
              </option>
            ))}
          </Field>
        </Popover>
      </div>
      {(chips.length > 0 || isFiltering(filter) || summary !== "") && (
        <div className="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
          {chips.map((chip) => (
            <Chip key={chip.label} {...chip} />
          ))}
          <p role="status">{summary}</p>
          {isFiltering(filter) && (
            <Button
              variant="ghost"
              size="sm"
              onClick={() => {
                onSearch("")
                onChoose(NO_FILTER)
              }}
            >
              Bỏ lọc
            </Button>
          )}
        </div>
      )}
    </div>
  )
}
