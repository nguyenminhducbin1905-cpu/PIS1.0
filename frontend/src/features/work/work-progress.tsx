import { useState, type KeyboardEvent } from "react"

import { Progress } from "@/components/ui/progress"
import {
  COMMIT_KEYS,
  IDLE,
  input,
  SLIDER_MAX,
  SLIDER_STEP,
  valueToCommit,
  type DragState,
} from "./progress-drag"

type WorkProgressProps = {
  /** Vang mat nghia la "chua co tien do" (khong phai 0%), theo luat R9. */
  value?: number
  /**
   * Co thi hien thanh keo de dat tien do (task la dang mo); khong co thi chi de xem (Goal, Project, task cha, task Xong,
   * task Huy). Tra ve Promise: thanh giu so vua tha cho toi khi gui xong; loi thi tro ve gia tri cua may chu.
   */
  onCommit?: (progress: number) => Promise<unknown>
  /** Dang co thao tac khac chay: thanh bo qua thay doi nhung van giu focus ban phim (khong dung disabled). */
  busy?: boolean
}

/**
 * Component DUY NHAT hien tien do o moi trang. Che do xem: thanh Progress va so %. Che do keo (task): input range 0
 * den 95 buoc 5; keo chi doi so tai cho, tha tay hoac nha phim moi luu. Trong luc keo hoac dang gui, du lieu moi tai ve
 * khong ghi de so dang hien (nut keo khong nhay).
 */
export function WorkProgress({
  value,
  onCommit,
  busy = false,
}: WorkProgressProps) {
  const [drag, setDrag] = useState<DragState>(IDLE)
  const [sending, setSending] = useState(false)

  if (value === undefined) {
    return <p className="text-xs text-muted-foreground">Chưa có tiến độ</p>
  }

  const shown = drag.draft ?? value

  if (onCommit === undefined) {
    return (
      <div className="flex items-center gap-2">
        <Progress value={value} aria-label="Tiến độ (%)" className="flex-1" />
        <span className="w-10 text-right text-xs tabular-nums">{value}%</span>
      </div>
    )
  }

  const save = onCommit
  const saved = value
  const locked = busy || sending

  function commit() {
    const next = valueToCommit(drag, saved)
    if (next === null) {
      setDrag(IDLE)
      return
    }
    setSending(true)
    void save(next)
      .catch(() => undefined)
      .finally(() => {
        setSending(false)
        setDrag(IDLE)
      })
  }

  function handleKeyUp(event: KeyboardEvent<HTMLInputElement>) {
    if (COMMIT_KEYS.has(event.key)) {
      commit()
    }
  }

  return (
    <div className="flex flex-1 items-center gap-2">
      <input
        type="range"
        min={0}
        max={SLIDER_MAX}
        step={SLIDER_STEP}
        value={Math.min(shown, SLIDER_MAX)}
        aria-label="Tiến độ (%)"
        aria-valuetext={`${shown}%`}
        aria-busy={locked}
        className="h-2 min-w-0 flex-1 cursor-pointer touch-pan-y accent-primary aria-busy:cursor-progress"
        onChange={(event) =>
          setDrag((state) => input(state, Number(event.target.value), locked))
        }
        onPointerUp={commit}
        onKeyUp={handleKeyUp}
        // Trinh duyet gianh cu cham de cuon trang: khong luu, tra ve gia tri da luu.
        onPointerCancel={() => setDrag(IDLE)}
      />
      <span className="w-10 text-right text-xs tabular-nums">{shown}%</span>
    </div>
  )
}
