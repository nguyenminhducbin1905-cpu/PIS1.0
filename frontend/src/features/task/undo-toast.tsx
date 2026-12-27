import { useEffect, useState, useSyncExternalStore } from "react"
import { X } from "lucide-react"

import { Button } from "@/components/ui/button"
import { describeApiError } from "@/lib/api/errors"
import { useTaskCommand } from "./task-api"
import {
  offeredUndo,
  offerUndo,
  subscribeUndo,
  undoSteps,
  type UndoOffer,
} from "./undo"

/** Loi moi tu cat di sau chung nay (ms), tru khi con tro dang o tren no. */
const SHOWN_FOR = 8_000

const UNDO_ERRORS = {
  404: "Task không còn tồn tại.",
  409: "Không mở lại được: Project, Goal hoặc task cha chứa việc này đã đóng, hoặc trạng thái đã thay đổi.",
}

function Toast({ offer }: { offer: UndoOffer }) {
  const command = useTaskCommand()
  const [held, setHeld] = useState(false)
  const waiting = held || command.isPending || command.isError

  useEffect(() => {
    if (waiting) {
      return
    }
    const timer = setTimeout(() => offerUndo(null), SHOWN_FOR)
    return () => clearTimeout(timer)
  }, [waiting])

  async function undo() {
    try {
      for (const step of undoSteps(offer)) {
        await command.mutateAsync(step)
      }
      // Trong luc cho co the da co loi moi moi hon: chi cat loi moi cua chinh minh.
      if (offeredUndo() === offer) {
        offerUndo(null)
      }
    } catch {
      // Loi da nam trong command.error va hien ngay ben duoi.
    }
  }

  return (
    <div
      role="status"
      className="fixed inset-x-4 bottom-[calc(var(--tabbar)+1rem)] z-20 mx-auto flex max-w-md items-center gap-2 rounded-xl bg-primary py-2 pr-2 pl-4 text-sm text-primary-foreground shadow-lg"
      onPointerEnter={() => setHeld(true)}
      onPointerLeave={() => setHeld(false)}
      onFocus={() => setHeld(true)}
      onBlur={() => setHeld(false)}
    >
      <p className="min-w-0 flex-1 py-1 break-words">
        {command.isError
          ? describeApiError(command.error, UNDO_ERRORS)
          : `${offer.how === "done" ? "Đã xong" : "Đã hủy"} "${offer.title}".`}
      </p>
      {!command.isError && (
        <Button
          size="sm"
          className="bg-brand-300 text-brand-950 hover:bg-brand-300/85"
          disabled={command.isPending}
          onClick={() => void undo()}
        >
          Hoàn tác
        </Button>
      )}
      <Button
        size="icon-sm"
        variant="ghost"
        className="text-primary-foreground hover:bg-white/15 hover:text-primary-foreground"
        aria-label="Đóng thông báo"
        onClick={() => offerUndo(null)}
      >
        <X />
      </Button>
    </div>
  )
}

/** "Đã xong ... Hoàn tác", hien o moi trang ngay sau khi danh dau xong hay huy mot viec. */
export function UndoToast() {
  const offer = useSyncExternalStore(subscribeUndo, offeredUndo)
  return offer && <Toast key={offer.key} offer={offer} />
}
