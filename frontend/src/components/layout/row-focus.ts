/**
 * Phim J, K nhay giua cac viec danh dau xong duoc: vi tri ke tiep trong danh sach dang hien. Viec vua xong bien mat thi
 * con tro ban phim mat theo, nen nho vi tri cu (last) de J vao dung viec dang nam o cho do. Tra null khi khong di duoc.
 */
export function nextRow(
  step: 1 | -1,
  current: number,
  last: number | null,
  count: number
): number | null {
  if (count === 0) {
    return null
  }
  if (current !== -1) {
    const next = current + step
    return next < 0 || next >= count ? null : next
  }
  if (last === null) {
    return step === 1 ? 0 : count - 1
  }
  return Math.max(0, Math.min(step === 1 ? last : last - 1, count - 1))
}
