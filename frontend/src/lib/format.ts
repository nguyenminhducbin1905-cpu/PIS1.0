/** Ngay (YYYY-MM-DD) sang dd/MM/yyyy. Cat chuoi, khong qua Date de khong lech mui gio. */
export function formatDate(date: string): string {
  const [year, month, day] = date.split("-")
  return `${day}/${month}/${year}`
}

/** Thoi diem (ISO) sang ngay theo mui gio cua trinh duyet. */
export function formatInstantDate(instant: string): string {
  return new Date(instant).toLocaleDateString("vi-VN")
}

/** Thoi diem (ISO) sang "ngay gio" theo mui gio cua trinh duyet. */
export function formatDateTime(instant: string): string {
  return new Date(instant).toLocaleString("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
  })
}

function pad(value: number): string {
  return String(value).padStart(2, "0")
}

/** Thoi diem (ISO) sang gia tri cua o datetime-local (gio dia phuong, dang YYYY-MM-DDTHH:mm). */
export function toDateTimeLocalValue(instant: string): string {
  const date = new Date(instant)
  return (
    `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}` +
    `T${pad(date.getHours())}:${pad(date.getMinutes())}`
  )
}

/** Gia tri cua o datetime-local (gio dia phuong) sang thoi diem ISO; rong thi tra ve undefined. */
export function fromDateTimeLocalValue(value: string): string | undefined {
  return value ? new Date(value).toISOString() : undefined
}

/** "01/01/2026 - 30/06/2026", hoac chi mot dau; null khi khong co ngay nao. */
export function formatDateRange(startDate?: string, dueDate?: string) {
  if (startDate && dueDate) {
    return `${formatDate(startDate)} - ${formatDate(dueDate)}`
  }
  if (startDate) {
    return `Từ ${formatDate(startDate)}`
  }
  if (dueDate) {
    return `Hạn ${formatDate(dueDate)}`
  }
  return null
}
