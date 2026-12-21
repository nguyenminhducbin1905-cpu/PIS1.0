import { useState } from "react"

import { Button } from "@/components/ui/button"
import { Card } from "@/components/ui/card"
import { CreatePanel } from "@/components/ui/create-panel"
import { describeApiError } from "@/lib/api/errors"
import { TagForm } from "./tag-form"
import {
  useCreateTag,
  useDeleteTag,
  useTags,
  useUpdateTag,
  type Tag,
} from "./tag-api"

const TAG_ERRORS = {
  400: "Dữ liệu không hợp lệ (tên tối đa 50 ký tự, màu dạng #RRGGBB).",
  404: "Tag không còn tồn tại.",
  409: "Tên tag đã tồn tại.",
}

export function TagPage() {
  const { data: tags, isPending, isError, error } = useTags()
  const createTag = useCreateTag()
  const updateTag = useUpdateTag()
  const deleteTag = useDeleteTag()

  const [editingId, setEditingId] = useState<number | null>(null)
  // Doi key de form them duoc dat lai tu dau sau khi them thanh cong.
  const [createFormKey, setCreateFormKey] = useState(0)

  function startEdit(tag: Tag) {
    updateTag.reset()
    setEditingId(tag.id)
  }

  function cancelEdit() {
    updateTag.reset()
    setEditingId(null)
  }

  function handleDelete(tag: Tag) {
    const confirmed = window.confirm(
      `Xóa tag "${tag.name}"? Tag sẽ được gỡ khỏi mọi task đang dùng.`
    )
    if (confirmed) {
      deleteTag.mutate(tag.id)
    }
  }

  return (
    <div className="flex flex-col gap-4">
      <h1 className="text-2xl font-semibold tracking-tight">Tag</h1>

      <CreatePanel key={createFormKey} title="Thêm tag" defaultOpen>
        <TagForm
          submitLabel="Thêm tag"
          pending={createTag.isPending}
          error={
            createTag.isError
              ? describeApiError(createTag.error, TAG_ERRORS)
              : null
          }
          onSubmit={(input) =>
            createTag.mutate(input, {
              onSuccess: () => setCreateFormKey((key) => key + 1),
            })
          }
        />
      </CreatePanel>

      {deleteTag.isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(deleteTag.error, TAG_ERRORS)}
        </p>
      )}

      {isPending && (
        <p className="text-sm text-muted-foreground">Đang tải...</p>
      )}

      {isError && (
        <p role="alert" className="text-sm text-destructive">
          {describeApiError(error)}
        </p>
      )}

      {tags && tags.length === 0 && (
        <p className="text-sm text-muted-foreground">Chưa có tag nào.</p>
      )}

      {tags && tags.length > 0 && (
        <Card className="py-1">
          <ul className="divide-y">
            {tags.map((tag) => (
              <li key={tag.id} className="py-3">
                {editingId === tag.id ? (
                  <TagForm
                    initial={tag}
                    submitLabel="Lưu"
                    pending={updateTag.isPending}
                    error={
                      updateTag.isError
                        ? describeApiError(updateTag.error, TAG_ERRORS)
                        : null
                    }
                    onSubmit={(input) =>
                      updateTag.mutate(
                        { id: tag.id, input },
                        { onSuccess: () => setEditingId(null) }
                      )
                    }
                    onCancel={cancelEdit}
                  />
                ) : (
                  <div className="flex items-center gap-3">
                    <span
                      aria-hidden
                      className="size-3 shrink-0 rounded-full ring-1 ring-black/20"
                      style={{ backgroundColor: tag.color }}
                    />
                    <span className="min-w-0 flex-1 truncate">{tag.name}</span>
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => startEdit(tag)}
                    >
                      Sửa
                    </Button>
                    <Button
                      variant="destructive"
                      size="sm"
                      disabled={deleteTag.isPending}
                      onClick={() => handleDelete(tag)}
                    >
                      Xóa
                    </Button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  )
}
