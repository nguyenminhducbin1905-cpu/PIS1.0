import { Check, X } from "lucide-react"

import { cn } from "@/lib/utils"

const CIRCLE =
  "flex size-5 shrink-0 items-center justify-center rounded-full border-[1.5px] [&_svg]:size-3.5 [&_svg]:stroke-3"

/**
 * O tron o dau moi dong viec, mot kieu cho moi trang: bam la danh dau xong. Viec da dong thi chi hien dau, muon mo lai
 * thi dung menu "⋯". Vung bam rong hon hinh tron (44px tren man hinh cam ung). data-done de phim J, K nhay toi.
 */
function DoneCircle({
  title,
  state = "open",
  disabled,
  onDone,
}: {
  title: string
  state?: "open" | "done" | "cancelled"
  disabled?: boolean
  onDone?: () => void
}) {
  if (state !== "open") {
    return (
      <span
        role="img"
        aria-label={state === "done" ? "Xong" : "Đã hủy"}
        className="flex size-8 shrink-0 items-center justify-center pointer-coarse:size-11"
      >
        <span
          className={cn(
            CIRCLE,
            state === "done"
              ? "border-brand-700 bg-brand-700 text-white"
              : "border-muted-foreground/60 text-muted-foreground"
          )}
        >
          {state === "done" ? <Check /> : <X />}
        </span>
      </span>
    )
  }
  return (
    <button
      type="button"
      data-done
      disabled={disabled}
      aria-label={`Đánh dấu xong: ${title}`}
      title="Đánh dấu xong"
      onClick={onDone}
      className="group/done flex size-8 shrink-0 cursor-pointer items-center justify-center rounded-full outline-none focus-visible:ring-3 focus-visible:ring-ring/50 disabled:cursor-progress pointer-coarse:size-11"
    >
      <span
        className={cn(
          CIRCLE,
          "border-[#7f837a] bg-card text-transparent transition-colors group-hover/done:border-brand-700 group-hover/done:bg-accent group-hover/done:text-brand-700 group-focus-visible/done:border-brand-700 group-focus-visible/done:text-brand-700 group-active/done:bg-brand-700 group-active/done:text-white"
        )}
      >
        <Check aria-hidden />
      </span>
    </button>
  )
}

export { DoneCircle }
