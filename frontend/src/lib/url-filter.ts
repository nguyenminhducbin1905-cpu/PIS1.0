import { useEffect, useState } from "react"
import { useSearchParams } from "react-router"

/**
 * Bo loc doc va ghi tham so tren URL (vi du /goals?goal=3, /tasks?project=inbox): tai lai trang van giu bo loc, va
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

/** Gia tri bo loc chon trong mot danh sach co dinh; thieu tham so hay chuoi la tra null. */
export function parseChoice<T extends string>(
  raw: string | null,
  choices: readonly T[]
): T | null {
  return choices.find((choice) => choice === raw) ?? null
}

/**
 * Dat nhieu tham so URL trong mot lan (null thi bo tham so). Thay URL hien tai (replace), khong chong them lich su moi
 * lan doi bo loc; cac tham so khac giu nguyen. Goi nhieu lan lien tiep trong mot lan bam thi lan sau de len lan truoc,
 * nen nut bo nhieu bo loc phai gom vao mot lan goi.
 */
export function useSetUrlParams(): (
  values: Record<string, string | null>
) => void {
  const [, setParams] = useSearchParams()

  return (values) =>
    setParams(
      (current) => {
        const next = new URLSearchParams(current)
        for (const [key, value] of Object.entries(values)) {
          if (value === null) {
            next.delete(key)
          } else {
            next.set(key, value)
          }
        }
        return next
      },
      { replace: true }
    )
}

/** Mot tham so URL: [gia tri, ham dat]. Dat null thi bo tham so. */
export function useUrlParam(
  key: string
): [string | null, (value: string | null) => void] {
  const [params] = useSearchParams()
  const setParams = useSetUrlParams()

  return [params.get(key), (value) => setParams({ [key]: value })]
}

/**
 * Trang duoc mo voi ?create=1 (menu "Tạo mới" cua trang Hom nay) thi mo san khung Them mot lan: tra true o lan dau,
 * roi bo tham so khoi URL (thay URL hien tai) de tai lai trang hay bam Back khong mo lai.
 *
 * @param what trang co nhieu khung Them thi moi khung mot gia tri, vi du ?create=project
 */
export function useCreateOnArrival(what = "1"): boolean {
  const [param, setParam] = useUrlParam("create")
  const [openOnArrival] = useState(param === what)
  useEffect(() => {
    if (param !== null) {
      setParam(null)
    }
  }, [param, setParam])
  return openOnArrival
}
