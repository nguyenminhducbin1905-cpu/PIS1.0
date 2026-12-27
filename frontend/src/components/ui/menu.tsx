import * as React from "react"
import { Menu as MenuPrimitive } from "@base-ui/react/menu"
import { Ellipsis } from "lucide-react"

import { Button } from "@/components/ui/button"
import { cn } from "@/lib/utils"

/**
 * Menu tha xuong dung chung: "⋯" cua mot dong, "Tạo mới" cua trang Hom nay, "Khác" tren dien thoai. Dua tren Menu cua
 * Base UI: dong khi bam ra ngoai, nhan Esc (tra focus ve nut mo) hoac chon mot muc; di chuyen bang phim mui ten; tu lat
 * len tren khi nut nam sat mep duoi man hinh.
 */
function Menu({
  trigger,
  align = "end",
  children,
}: {
  /** Nut mo menu (mot Button). */
  trigger: React.ReactElement
  align?: "start" | "end"
  children: React.ReactNode
}) {
  return (
    <MenuPrimitive.Root modal={false}>
      <MenuPrimitive.Trigger render={trigger} />
      <MenuPopup align={align}>{children}</MenuPopup>
    </MenuPrimitive.Root>
  )
}

function MenuPopup({
  align,
  children,
}: {
  align: "start" | "end"
  children: React.ReactNode
}) {
  return (
    <MenuPrimitive.Portal>
      <MenuPrimitive.Positioner
        align={align}
        sideOffset={4}
        className="outline-hidden"
      >
        <MenuPrimitive.Popup className="min-w-44 origin-(--transform-origin) rounded-xl bg-popover p-1 text-popover-foreground shadow-lg ring-1 ring-black/5 outline-hidden transition-[scale,opacity] duration-100 data-ending-style:scale-[0.98] data-ending-style:opacity-0 data-starting-style:scale-[0.98] data-starting-style:opacity-0">
          {children}
        </MenuPrimitive.Popup>
      </MenuPrimitive.Positioner>
    </MenuPrimitive.Portal>
  )
}

const ITEM_CLASS =
  "flex min-h-8 w-full cursor-pointer items-center rounded-lg px-2.5 py-1 text-sm outline-hidden select-none data-disabled:pointer-events-none data-disabled:opacity-50 data-highlighted:bg-muted pointer-coarse:min-h-11"

/** Mot muc cua menu. danger: viec khong lay lai duoc (Xoa vinh vien), luon dat cuoi, sau MenuSeparator. */
function MenuItem({
  danger = false,
  className,
  ...props
}: Omit<MenuPrimitive.Item.Props, "className"> & {
  danger?: boolean
  className?: string
}) {
  return (
    <MenuPrimitive.Item
      className={cn(
        ITEM_CLASS,
        danger && "text-destructive data-highlighted:bg-destructive/10",
        className
      )}
      {...props}
    />
  )
}

/** Mot muc dan toi trang khac: truyen render={<Link to="..." />}. */
function MenuLink(props: Omit<MenuPrimitive.LinkItem.Props, "className">) {
  return (
    <MenuPrimitive.LinkItem closeOnClick className={ITEM_CLASS} {...props} />
  )
}

function MenuSeparator() {
  return <MenuPrimitive.Separator className="mx-2 my-1 h-px bg-border" />
}

/** Noi moi nut "⋯" voi mot menu duy nhat (MoreMenuRoot); noi dung kem theo la cac muc cua dong vua bam. */
const moreMenu = MenuPrimitive.createHandle<React.ReactNode>()

/** Nut "⋯" o cuoi mot dong: moi thao tac phu cua dong do. name de trinh doc man hinh biet la cua muc nao. */
function MoreMenu({
  name,
  children,
}: {
  name: string
  /** Cac MenuItem cua dong nay. */
  children: React.ReactNode
}) {
  return (
    <MenuPrimitive.Trigger
      handle={moreMenu}
      payload={children}
      render={
        <Button
          variant="ghost"
          size="icon-sm"
          className="text-muted-foreground pointer-coarse:min-w-11"
          aria-label={`Thao tác khác: ${name}`}
        >
          <Ellipsis />
        </Button>
      }
    />
  )
}

/**
 * Menu cua moi nut "⋯", dat mot lan trong khung trang. Danh sach ca nghin dong van chi co mot menu, nen go vao o tim
 * khong phai dung lai nghin menu.
 */
function MoreMenuRoot() {
  return (
    <MenuPrimitive.Root handle={moreMenu} modal={false}>
      {({ payload }) => <MenuPopup align="end">{payload}</MenuPopup>}
    </MenuPrimitive.Root>
  )
}

export { Menu, MenuItem, MenuLink, MenuSeparator, MoreMenu, MoreMenuRoot }
