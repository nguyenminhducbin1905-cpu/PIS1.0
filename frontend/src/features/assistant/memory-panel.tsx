import { useState } from "react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { Input } from "@/components/ui/input"
import { MenuItem, MenuSeparator, MoreMenu } from "@/components/ui/menu"
import { describeApiError } from "@/lib/api/errors"
import { formatInstantDate } from "@/lib/format"
import { matchesSearch } from "@/lib/search"
import {
  useCreateMemory,
  useDeleteMemory,
  useEmbeddingProgress,
  useMemories,
  useRebuildEmbeddings,
  useUpdateMemory,
  type Memory,
} from "./memory-api"
import { MemoryForm } from "./memory-form"

const SOURCE_LABELS: Record<Memory["source"], string> = {
  MANUAL: "nhập tay",
  CHAT: "nhờ trợ lý nhớ",
}

function MemoryItem({ memory }: { memory: Memory }) {
  const updateMemory = useUpdateMemory()
  const deleteMemory = useDeleteMemory()
  const [editing, setEditing] = useState(false)

  function stopEditing() {
    updateMemory.reset()
    setEditing(false)
  }

  function handleDelete() {
    const confirmed = window.confirm(
      `Xóa Memory này? Trợ lý quên ngay, không lấy lại được.\n\n${memory.content}`
    )
    if (confirmed) {
      deleteMemory.mutate(memory.id)
    }
  }

  if (editing) {
    return (
      <MemoryForm
        initial={memory.content}
        submitLabel="Lưu"
        pending={updateMemory.isPending}
        error={updateMemory.error}
        onSubmit={(content) =>
          updateMemory.mutate(
            { id: memory.id, content },
            { onSuccess: stopEditing }
          )
        }
        onCancel={stopEditing}
      />
    )
  }
  return (
    <div className="flex flex-wrap items-start gap-x-3 gap-y-1">
      <div className="flex min-w-48 flex-1 flex-col gap-0.5">
        <p className="text-sm break-words whitespace-pre-line">
          {memory.content}
        </p>
        <p className="text-xs text-muted-foreground">
          Lưu {formatInstantDate(memory.createdAt)},{" "}
          {SOURCE_LABELS[memory.source]}
        </p>
        {deleteMemory.isError && (
          <p role="alert" className="text-sm text-destructive">
            {describeApiError(deleteMemory.error)}
          </p>
        )}
      </div>
      <MoreMenu name={memory.content}>
        <MenuItem onClick={() => setEditing(true)}>Sửa</MenuItem>
        <MenuSeparator />
        <MenuItem
          danger
          disabled={deleteMemory.isPending}
          onClick={handleDelete}
        >
          Xóa
        </MenuItem>
      </MoreMenu>
    </div>
  )
}

/**
 * Phan tim theo nghia da kip chua (SRS H5). Binh thuong may chu tu lam; nut Tao lai chi de dung khi ket qua tim co ve
 * sai (BR-22).
 */
function SearchIndex() {
  const { data } = useEmbeddingProgress()
  const rebuild = useRebuildEmbeddings()

  if (!data) {
    return null
  }
  const waiting = data.total - data.ready
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-muted-foreground">
      <p role="status">
        {waiting === 0
          ? `Trợ lý tìm được trong cả ${data.total} mục (Memory, task và sự kiện).`
          : `Còn ${waiting} trên ${data.total} mục chờ AI đọc để tìm được theo nghĩa. Trong lúc chờ, trợ lý vẫn tìm được theo chữ.`}
      </p>
      <Button
        variant="ghost"
        size="sm"
        disabled={rebuild.isPending || waiting > 0}
        onClick={() => rebuild.mutate()}
      >
        Tạo lại từ đầu
      </Button>
      {rebuild.isError && (
        <p role="alert" className="text-destructive">
          {describeApiError(rebuild.error)}
        </p>
      )}
    </div>
  )
}

/** Nhung dieu tro ly nho lau dai (SRS H12). Chi chu them, sua, xoa; AI chi doc. */
export function MemoryPanel() {
  const { data: memories, isPending, isError, error } = useMemories()
  const createMemory = useCreateMemory()
  const [search, setSearch] = useState("")
  // Doi key de form them duoc dat lai tu dau sau khi them thanh cong.
  const [createFormKey, setCreateFormKey] = useState(0)

  const shown = memories?.filter((memory) =>
    matchesSearch(memory.content, search)
  )

  return (
    <>
      <CreatePanel key={createFormKey} title="Thêm Memory" defaultOpen>
        <MemoryForm
          submitLabel="Thêm"
          pending={createMemory.isPending}
          error={createMemory.error}
          onSubmit={(content) =>
            createMemory.mutate(content, {
              onSuccess: () => setCreateFormKey((key) => key + 1),
            })
          }
        />
      </CreatePanel>

      {isPending && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}
      {isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(error)}
        </p>
      )}

      {memories && memories.length === 0 && (
        <p className="text-sm text-muted-foreground">
          Chưa có Memory nào. Ghi lại lời dặn, thói quen, quy định, cỡ áo của
          người thân, để sau này hỏi là có.
        </p>
      )}

      {memories && shown && memories.length > 0 && (
        <>
          <div className="flex flex-wrap items-center gap-3">
            <Input
              type="search"
              aria-label="Tìm trong Memory"
              placeholder="Tìm trong Memory..."
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              className="min-w-48 flex-1 bg-card"
            />
            <p role="status" className="text-sm text-muted-foreground">
              {shown.length === memories.length
                ? `${memories.length} mục`
                : `${shown.length} trên ${memories.length} mục`}
            </p>
          </div>
          {shown.length > 0 && (
            <Card className="py-1">
              <ul className="divide-y">
                {shown.map((memory) => (
                  <li key={memory.id} className="py-3">
                    <MemoryItem memory={memory} />
                  </li>
                ))}
              </ul>
            </Card>
          )}
        </>
      )}

      <SearchIndex />
    </>
  )
}
