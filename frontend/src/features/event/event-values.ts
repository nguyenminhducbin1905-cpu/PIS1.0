import type { components } from "@/lib/api/schema"
import { hhmm } from "@/lib/local-date"

type Schemas = components["schemas"]

/**
 * Gia tri cua form su kien, dung dang ma o input tra ve: ngay "YYYY-MM-DD" (input type=date), gio "HH:mm"
 * (input type=time), chuoi rong la chua nhap. Day la ngay gio DIA PHUONG theo mui gio tai khoan; may chu quy doi
 * (SRS E2), giao dien khong quy doi gi. Ngay ket thuc BAO GOM.
 */
export type EventFormValues = {
  title: string
  description: string
  location: string
  reminderNote: string
  projectId?: number
  taskId?: number
  allDay: boolean
  startDate: string
  endDate: string
  startTime: string
  endTime: string
}

/** Gia tri mac dinh khi tao: mot gio tu 09:00 vao ngay duoc chon (mac dinh hom nay theo may chu). */
export function emptyEventValues(date: string): EventFormValues {
  return {
    title: "",
    description: "",
    location: "",
    reminderNote: "",
    allDay: false,
    startDate: date,
    endDate: date,
    startTime: "09:00",
    endTime: "10:00",
  }
}

export function valuesFromEvent(
  event: Schemas["EventResponse"]
): EventFormValues {
  return {
    title: event.title,
    description: event.description ?? "",
    location: event.location ?? "",
    reminderNote: event.reminderNote ?? "",
    projectId: event.projectId,
    taskId: event.taskId,
    allDay: event.allDay,
    startDate: event.startDate,
    endDate: event.endDate,
    startTime: event.startTime ? hhmm(event.startTime) : "",
    endTime: event.endTime ? hhmm(event.endTime) : "",
  }
}

/**
 * Kiem tra truoc khi gui, cung luat voi EventTimes o may chu (may chu van kiem lai). Tra ve cau loi hoac null.
 * So sanh chuoi YYYY-MM-DD va HH:mm theo thu tu tu dien la dung thu tu thoi gian.
 */
export function validateEventValues(values: EventFormValues): string | null {
  if (values.title.trim() === "") {
    return "Cần tiêu đề."
  }
  if (values.startDate === "" || values.endDate === "") {
    return "Cần ngày bắt đầu và ngày kết thúc."
  }
  if (values.endDate < values.startDate) {
    return "Ngày kết thúc phải từ ngày bắt đầu trở đi."
  }
  if (values.allDay) {
    return null
  }
  if (values.startTime === "" || values.endTime === "") {
    return "Cần giờ bắt đầu và giờ kết thúc (hoặc chọn Cả ngày)."
  }
  if (
    values.endDate === values.startDate &&
    values.endTime < values.startTime
  ) {
    return "Giờ kết thúc trước giờ bắt đầu. Nếu sự kiện qua nửa đêm, hãy chọn ngày kết thúc là hôm sau."
  }
  return null
}

/** Gia tri form sang than request; ca ngay thi khong gui gio. */
export function toEventRequest(
  values: EventFormValues
): Schemas["EventRequest"] {
  return {
    title: values.title.trim(),
    description: values.description.trim() || undefined,
    location: values.location.trim() || undefined,
    reminderNote: values.reminderNote.trim() || undefined,
    projectId: values.projectId,
    taskId: values.taskId,
    allDay: values.allDay,
    startDate: values.startDate,
    endDate: values.endDate,
    startTime: values.allDay ? undefined : values.startTime,
    endTime: values.allDay ? undefined : values.endTime,
  }
}
