import { addDays, addMinutes, hhmm } from "@/lib/local-date"
import { formatDate } from "@/lib/format"

/**
 * Nut chon nhanh gio nhac (SRS R12). Chi la cach dien ngay gio: may chu luon luu gio tuyet doi. Moi moc la ngay
 * "YYYY-MM-DD" va gio "HH:mm" theo mui gio TAI KHOAN; khong dung dong ho hay mui gio cua trinh duyet.
 */
export type LocalMoment = { date: string; time: string }

export type ReminderPreset = { key: string; label: string; at: LocalMoment }

/** Gio nhac buoi sang. Nhac truoc han 1 gio cua task do may chu tu tao (SRS R12), khong phai nut chon nhanh. */
const MORNING = "07:00"

/** Task: "07:00 ngay han" va "07:00 hom truoc"; khong co han thi khong co nut nao. */
export function taskPresets(dueDate: string | undefined): ReminderPreset[] {
  if (!dueDate) {
    return []
  }
  return [
    {
      key: "due-morning",
      label: "07:00 ngày hạn",
      at: { date: dueDate, time: MORNING },
    },
    {
      key: "day-before",
      label: "07:00 hôm trước",
      at: { date: addDays(dueDate, -1), time: MORNING },
    },
  ]
}

export type EventTiming = {
  allDay: boolean
  startDate: string
  /** "HH:mm" hoac "HH:mm:ss"; su kien ca ngay thi khong co. */
  startTime?: string
}

/**
 * Su kien co gio: "truoc 15 phut", "truoc 1 gio" (di theo gio bat dau). Su kien ca ngay: "07:00 ngay dien ra"
 * ("truoc 15 phut" cua 00:00 se la 23:45 hom truoc, vo nghia).
 */
export function eventPresets(event: EventTiming): ReminderPreset[] {
  if (!event.startDate) {
    return []
  }
  if (event.allDay) {
    return [
      {
        key: "day-morning",
        label: "07:00 ngày diễn ra",
        at: { date: event.startDate, time: MORNING },
      },
    ]
  }
  if (!event.startTime) {
    return []
  }
  return [
    {
      key: "before-15",
      label: "Trước 15 phút",
      at: addMinutes(event.startDate, event.startTime, -15),
    },
    {
      key: "before-60",
      label: "Trước 1 giờ",
      at: addMinutes(event.startDate, event.startTime, -60),
    },
  ]
}

/** Nut bat san khi TAO su kien co gio; ca ngay va luc sua thi khong bat san (khoi tao nhac trung). */
export function defaultEventPresetKeys(event: EventTiming): string[] {
  return event.allDay ? [] : ["before-15"]
}

/** Moc da qua (hoac dung bay gio): may chu se tra 400, nen tat nut. So chuoi "YYYY-MM-DD HH:mm" la dung thu tu. */
export function isPast(at: LocalMoment, now: LocalMoment): boolean {
  return `${at.date} ${hhmm(at.time)}` <= `${now.date} ${hhmm(now.time)}`
}

export function sameMoment(a: LocalMoment, b: LocalMoment): boolean {
  return a.date === b.date && hhmm(a.time) === hhmm(b.time)
}

/** Vi du "07:00 21/12/2026". */
export function momentLabel(at: LocalMoment): string {
  return `${hhmm(at.time)} ${formatDate(at.date)}`
}

/** Nhac chon trong form TAO (chua co dich de luu): cac nut chon nhanh dang bat va cac gio tu nhap. */
export type ReminderDraft = { presetKeys: string[]; custom: LocalMoment[] }

/**
 * Ban nhap sang danh sach gio nhac se gui len may chu: bo nut khong con (doi han hay doi ca ngay lam mat nut), bo moc
 * da qua so voi now (may chu se tra 400), bo trung. Chua biet now (dang tai) thi giu het, may chu van kiem lai.
 */
export function draftMoments(
  draft: ReminderDraft,
  presets: ReminderPreset[],
  now: LocalMoment | undefined
): LocalMoment[] {
  const chosen = [
    ...presets
      .filter((preset) => draft.presetKeys.includes(preset.key))
      .map((preset) => preset.at),
    ...draft.custom,
  ]
  const result: LocalMoment[] = []
  for (const at of chosen) {
    if (now && isPast(at, now)) {
      continue
    }
    if (!result.some((other) => sameMoment(other, at))) {
      result.push({ date: at.date, time: hhmm(at.time) })
    }
  }
  return result
}
