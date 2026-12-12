import { Progress } from "@/components/ui/progress"

/** value vang mat nghia la "chua co tien do" (khong phai 0%), theo luat R9. */
export function WorkProgress({ value }: { value?: number }) {
  if (value === undefined) {
    return <p className="text-xs text-muted-foreground">Chưa có tiến độ</p>
  }

  return (
    <div className="flex items-center gap-2">
      <Progress value={value} className="flex-1" />
      <span className="w-10 text-right text-xs tabular-nums">{value}%</span>
    </div>
  )
}
