/**
 * Lay ten file tu header Content-Disposition (vi du `attachment; filename="pis-export-20261221-0010.json"`).
 * Khong co header hoac khong co filename thi null. Ten chi lay phan cuoi sau dau / hoac \ de khong ghi ra ngoai
 * thu muc tai ve.
 */
export function fileNameFromDisposition(header: string | null): string | null {
  if (header === null) {
    return null
  }
  const match =
    /filename="([^"]+)"/i.exec(header) ?? /filename=([^;\s]+)/i.exec(header)
  if (match === null) {
    return null
  }
  const name = match[1].split(/[/\\]/).pop()?.trim() ?? ""
  return name === "" ? null : name
}
