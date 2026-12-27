import { useEffect, useRef, useState } from "react"
import { useNavigate } from "react-router"
import { Keyboard } from "lucide-react"

import { Button } from "@/components/ui/button"
import { Popover } from "@/components/ui/popover"
import { nextRow } from "./row-focus"

const SHORTCUTS = [
  { keys: "N", what: "Thêm nhanh một việc hay một lịch" },
  { keys: "/", what: "Tìm trong trang Task" },
  { keys: "J  K", what: "Sang việc kế tiếp, về việc trước" },
  { keys: "Space", what: "Đánh dấu xong việc đang chọn" },
  { keys: "?", what: "Mở bảng này" },
]

/** O nhap ma phim tat dua con tro toi. O nam o trang khac thi trang do doc state nay de focus khi mo. */
export type FocusOnArrival = { focus?: "add" | "search" }

/** Dang go chu, hay dang mo menu, hop noi thi phim mot chu khong phai la phim tat. */
function isBusyWithKeys(target: EventTarget | null): boolean {
  return (
    target instanceof HTMLElement &&
    target.closest(
      "input, textarea, select, [contenteditable], [role=menu], [role=dialog]"
    ) !== null
  )
}

/**
 * Phim tat cua ca web va bang ghi lai chung. Moi phim chi dua con tro toi mot thu da co san tren trang (o Them nhanh, o
 * tim, o tron danh dau xong), khong tu ghi gi.
 */
export function Shortcuts() {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const lastRow = useRef<number | null>(null)

  useEffect(() => {
    function focusOr(input: string, path: string, state: FocusOnArrival) {
      const target = document.querySelector<HTMLElement>(
        `[data-hotkey="${input}"]`
      )
      if (target) {
        target.focus()
      } else {
        void navigate(path, { state })
      }
    }

    function moveRow(step: 1 | -1) {
      const rows = [
        ...document.querySelectorAll<HTMLElement>("[data-done]:not(:disabled)"),
      ]
      const next = nextRow(
        step,
        rows.indexOf(document.activeElement as HTMLElement),
        lastRow.current,
        rows.length
      )
      if (next !== null) {
        lastRow.current = next
        rows[next].focus()
      }
    }

    function handleKeyDown(event: KeyboardEvent) {
      if (
        event.ctrlKey ||
        event.metaKey ||
        event.altKey ||
        event.isComposing ||
        isBusyWithKeys(event.target)
      ) {
        return
      }
      switch (event.key) {
        case "n":
        case "N":
          focusOr("add", "/", { focus: "add" })
          break
        case "/":
          focusOr("search", "/tasks", { focus: "search" })
          break
        case "j":
        case "J":
          moveRow(1)
          break
        case "k":
        case "K":
          moveRow(-1)
          break
        case "?":
          setOpen(true)
          break
        default:
          return
      }
      // Phim vua dua con tro vao o nhap khong duoc roi luon vao o do.
      event.preventDefault()
    }

    window.addEventListener("keydown", handleKeyDown)
    return () => window.removeEventListener("keydown", handleKeyDown)
  }, [navigate])

  return (
    <Popover
      title="Phím tắt"
      side="top"
      align="start"
      open={open}
      onOpenChange={setOpen}
      trigger={
        <Button
          variant="ghost"
          className="h-9 justify-start gap-2.5 rounded-lg border-0 px-2.5 font-normal text-sidebar-foreground hover:bg-sidebar-accent/60"
        >
          <Keyboard aria-hidden />
          Phím tắt
        </Button>
      }
    >
      <dl className="grid grid-cols-[auto_minmax(0,1fr)] items-baseline gap-x-4 gap-y-2">
        {SHORTCUTS.map(({ keys, what }) => (
          <div key={keys} className="contents">
            <dt className="flex gap-1">
              {keys.split("  ").map((key) => (
                <kbd
                  key={key}
                  className="min-w-6 rounded-md bg-muted px-1.5 py-0.5 text-center font-sans text-xs font-medium"
                >
                  {key}
                </kbd>
              ))}
            </dt>
            <dd>{what}</dd>
          </div>
        ))}
      </dl>
    </Popover>
  )
}
