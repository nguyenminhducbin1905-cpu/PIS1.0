import * as React from "react"

import { cn } from "@/lib/utils"

/** O tick dung chung: mau chinh, con tro tay, to hon mot chut tren man hinh cam ung. */
function Checkbox({
  className,
  ...props
}: Omit<React.ComponentProps<"input">, "type">) {
  return (
    <input
      type="checkbox"
      data-slot="checkbox"
      className={cn(
        "size-4 shrink-0 cursor-pointer accent-primary disabled:cursor-not-allowed pointer-coarse:size-5",
        className
      )}
      {...props}
    />
  )
}

export { Checkbox }
