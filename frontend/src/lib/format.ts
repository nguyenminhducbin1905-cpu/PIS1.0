/** Ngay (YYYY-MM-DD) sang dd/MM/yyyy. Cat chuoi, khong qua Date de khong lech mui gio. */
export function formatDate(date: string): string {
  const [year, month, day] = date.split("-")
  return `${day}/${month}/${year}`
}

/** Thoi diem (ISO) sang ngay theo mui gio cua trinh duyet. */
export function formatInstantDate(instant: string): string {
  return new Date(instant).toLocaleDateString("vi-VN")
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
