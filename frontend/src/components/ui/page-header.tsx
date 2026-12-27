import type { ReactNode } from "react"

/** Dau trang dung chung: ten trang, mot dong phu, va cac nut cua trang o ben phai. Trang nao cung bat dau cung mot cho. */
function PageHeader({
  title,
  sub,
  children,
}: {
  title: string
  sub?: ReactNode
  children?: ReactNode
}) {
  return (
    <div className="flex flex-wrap items-start justify-between gap-x-4 gap-y-3">
      <div className="flex min-w-0 flex-1 basis-40 flex-col gap-1">
        <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
        {sub && <p className="text-sm text-muted-foreground">{sub}</p>}
      </div>
      {children && (
        <div className="flex min-h-8 items-center gap-2">{children}</div>
      )}
    </div>
  )
}

export { PageHeader }
