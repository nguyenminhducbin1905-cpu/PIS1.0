import { cn } from "@/lib/utils"

/** Cham mau cua Tag, co vien manh de mau rat nhat van thay. Khong co mau thi la vong rong. */
function ColorDot({
  color,
  className,
}: {
  color?: string
  className?: string
}) {
  return (
    <span
      aria-hidden
      className={cn(
        "inline-block size-2.5 shrink-0 rounded-full ring-1 ring-black/20",
        className
      )}
      style={{ backgroundColor: color }}
    />
  )
}

export { ColorDot }
