import { Button } from "@/components/ui/button"

/**
 * Nhom nut chon mot trong nhieu dang vien thuoc (Danh sach / Thang cua Lich, 7 / 30 / 90 ngay cua Thong ke). Nut dang
 * chon co aria-pressed; value vang mat thi chua nut nao duoc chon (hai nut cham de xuat).
 */
function Segmented<T extends string | number>({
  options,
  value,
  onChange,
  label,
}: {
  options: { value: T; label: string }[]
  value: T | undefined
  onChange: (value: T) => void
  /** Ten cua nhom cho trinh doc man hinh. */
  label: string
}) {
  return (
    <div
      role="group"
      aria-label={label}
      className="flex items-center gap-1 rounded-full bg-card p-1 shadow-[0_1px_2px_rgb(0_0_0/0.04)] ring-1 ring-black/[0.04]"
    >
      {options.map((option) => (
        <Button
          key={option.value}
          size="sm"
          variant={option.value === value ? "default" : "ghost"}
          aria-pressed={option.value === value}
          onClick={() => onChange(option.value)}
        >
          {option.label}
        </Button>
      ))}
    </div>
  )
}

export { Segmented }
