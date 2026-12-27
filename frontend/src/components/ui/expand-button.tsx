import { ChevronRight } from "lucide-react"

import { Button } from "@/components/ui/button"
import { cn } from "@/lib/utils"

/** Mui ten dau dong de mo hay gap phan nam ben trong: subtask cua task cha, Project cua Goal. Cung cho voi o tron. */
function ExpandButton({
  open,
  what,
  disabled,
  onToggle,
}: {
  open: boolean
  /** Cai duoc mo ra, vi du "các subtask của Viết báo cáo". */
  what: string
  disabled?: boolean
  onToggle: () => void
}) {
  return (
    <Button
      variant="ghost"
      size="icon"
      className="text-muted-foreground aria-expanded:not-hover:bg-transparent pointer-coarse:min-w-11"
      aria-label={`${open ? "Gập" : "Mở"} ${what}`}
      aria-expanded={open}
      disabled={disabled}
      onClick={onToggle}
    >
      <ChevronRight
        className={cn("transition-transform", open && "rotate-90")}
      />
    </Button>
  )
}

export { ExpandButton }
