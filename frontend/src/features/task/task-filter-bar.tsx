import type { ReactNode } from "react"

import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { NativeSelect } from "@/components/ui/native-select"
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

/** Mot o chon cua bo loc: lua chon dang dung tu noi len nghia cua no, nen nhan chi danh cho trinh doc man hinh. */
function FilterSelect({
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
  return (
    <NativeSelect
      aria-label={label}
      className="sm:w-auto"
      value={value}
      onChange={(event) => onChange(event.target.value)}
    >
      {children}
    </NativeSelect>
  )
}

/** O tim va cac o loc cua trang Task (SRS R15). Dien thoai: hai cot; man hinh rong: mot hang. */
export function TaskFilterBar({
  filter,
  tags,
  summary,
  onSearch,
  onChoose,
  children,
}: {
  filter: TaskFilter
  tags: TagOption[]
  /** Dong ket qua (filterSummary); rong thi khong hien. */
  summary: string
  onSearch: (search: string) => void
  onChoose: (patch: Partial<TaskFilterChoices>) => void
  /** O Xem (pham vi Project). */
  children: ReactNode
}) {
  return (
    <div className="flex flex-col gap-3">
      <Input
        type="search"
        aria-label="Tìm task"
        placeholder="Tìm trong tiêu đề và mô tả..."
        value={filter.search}
        onChange={(event) => onSearch(event.target.value)}
        className="bg-card"
      />
      <div className="grid grid-cols-2 items-center gap-2 sm:flex sm:flex-wrap">
        {children}
        <FilterSelect
          label="Lọc theo trạng thái"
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
        </FilterSelect>
        <FilterSelect
          label="Lọc theo hạn"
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
        </FilterSelect>
        <FilterSelect
          label="Lọc theo ưu tiên"
          value={filter.priority ?? ""}
          onChange={(value) =>
            onChoose({ priority: parseChoice(value, PRIORITIES) })
          }
        >
          <option value="">Mọi ưu tiên</option>
          {PRIORITIES.map((priority) => (
            <option key={priority} value={priority}>
              Ưu tiên {PRIORITY_LABELS[priority].toLowerCase()}
            </option>
          ))}
        </FilterSelect>
        <FilterSelect
          label="Lọc theo tag"
          value={filter.tagId ?? ""}
          onChange={(value) =>
            onChoose({ tagId: value === "" ? null : Number(value) })
          }
        >
          <option value="">Mọi tag</option>
          {tags.map((tag) => (
            <option key={tag.id} value={tag.id}>
              {tag.name}
            </option>
          ))}
        </FilterSelect>
      </div>
      <div className="flex flex-wrap items-center gap-x-2 text-sm text-muted-foreground">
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
    </div>
  )
}
