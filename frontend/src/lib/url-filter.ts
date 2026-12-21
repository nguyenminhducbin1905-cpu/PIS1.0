import { useEffect, useState } from "react"
import { useSearchParams } from "react-router"

/**
 * Bo loc doc va ghi tham so tren URL (vi du /projects?goal=3, /tasks?project=inbox): tai lai trang van giu bo loc, va
 * trang khac link thang toi danh sach da loc. Chi danh cho bo loc; trang thai khac cua trang van giu trong trang.
 */

/**
 * Gia tri bo loc tu tham so URL: tu khoa cho phep (vi du "inbox", "none") hoac id so co trong danh sach. Id la so ma
 * danh sach chua tai (knownIds undefined) thi tam nhan; id khong con ton tai, chuoi la, hay thieu tham so tra null,
 * nghia la "Tat ca".
 */
export function parseIdFilter(
  raw: string | null,
  keywords: readonly string[],
  knownIds?: readonly number[]
): string | null {
  if (raw === null) {
    return null
  }
  if (keywords.includes(raw)) {
    return raw
  }
  if (
    /^[1-9]\d*$/.test(raw) &&
    (knownIds === undefined || knownIds.includes(Number(raw)))
  ) {
    return raw
  }
  return null
}

/**
 * Mot tham so URL: [gia tri, ham dat]. Dat null thi bo tham so. Thay URL hien tai (replace), khong chong them lich su
 * moi lan doi bo loc; cac tham so khac giu nguyen.
 */
export function useUrlParam(
  key: string
): [string | null, (value: string | null) => void] {
  const [params, setParams] = useSearchParams()

  function set(value: string | null) {
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        if (value === null) {
          next.delete(key)
        } else {
          next.set(key, value)
        }
        return next
      },
      { replace: true }
    )
  }

  return [params.get(key), set]
}

/**
 * Trang duoc mo voi ?create=1 (menu "Tạo mới" cua trang Hom nay) thi mo san khung Them mot lan: tra true o lan dau,
 * roi bo tham so khoi URL (thay URL hien tai) de tai lai trang hay bam Back khong mo lai.
 */
export function useCreateOnArrival(): boolean {
  const [param, setParam] = useUrlParam("create")
  const [openOnArrival] = useState(param === "1")
  useEffect(() => {
    if (param !== null) {
      setParam(null)
    }
  }, [param, setParam])
  return openOnArrival
}
