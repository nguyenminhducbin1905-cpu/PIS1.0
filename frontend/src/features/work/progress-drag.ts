/**
 * Luat cua thanh keo tien do (trang Task), tach khoi React de test duoc. Thanh chi toi 95, buoc 5: 100% khong phai mot
 * con so ma la chuyen sang Xong (R3: ghi thoi diem xong, doi task cha, bo qua nhac, vao thong ke), nen di qua nut Xong.
 */
export const SLIDER_MAX = 95
export const SLIDER_STEP = 5

/**
 * draft: so dang hien trong luc tuong tac (rong khi khong tuong tac thi hien gia tri may chu). changed: su kien thay
 * doi da chay trong luot nay. Chi luu khi changed: cham vao nut keo roi nhac tay (khong keo) khong duoc luu, ke ca khi
 * trinh duyet da tu dat nut keo o moc gan nhat (33% thanh 35).
 */
export type DragState = { draft: number | null; changed: boolean }

export const IDLE: DragState = { draft: null, changed: false }

/** Su kien thay doi cua thanh keo. Dang gui thi bo qua (thanh khong nhuc nhich, khong doi so). */
export function input(
  state: DragState,
  value: number,
  busy: boolean
): DragState {
  if (busy) {
    return state
  }
  return { draft: value, changed: true }
}

/** Gia tri can luu khi tha tay hoac nha phim; rong neu khong co thay doi that hoac trung gia tri da luu. */
export function valueToCommit(state: DragState, saved: number): number | null {
  if (!state.changed || state.draft === null || state.draft === saved) {
    return null
  }
  return state.draft
}

/** Phim lam doi gia tri cua thanh keo: nha cac phim nay thi luu. */
export const COMMIT_KEYS = new Set([
  "ArrowLeft",
  "ArrowRight",
  "ArrowUp",
  "ArrowDown",
  "Home",
  "End",
  "PageUp",
  "PageDown",
])
