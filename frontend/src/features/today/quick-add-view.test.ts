import { describe, expect, it } from "vitest"

import { ApiError } from "@/lib/api/errors"
import {
  addRequest,
  isSaved,
  readAsQuestion,
  readReply,
} from "./quick-add-view"

describe("addRequest", () => {
  it("them chu mo dau theo loai dang chon", () => {
    expect(addRequest("task", " nộp báo cáo 17h thứ Sáu ")).toEqual({
      kind: "task",
      message: "thêm việc nộp báo cáo 17h thứ Sáu",
    })
    expect(addRequest("event", "họp nhóm 15h mai")).toEqual({
      kind: "event",
      message: "thêm lịch họp nhóm 15h mai",
    })
  })

  it("cau da noi ro them gi thi gui nguyen van, theo dung loai cua cau", () => {
    for (const said of [
      "thêm lịch họp nhóm 15h mai",
      "Đặt lịch khám răng thứ Ba 9h",
      "tạo giúp tôi một buổi học nhóm 20h mai",
      "thêm họp nhóm 15h thứ Ba vào lịch",
    ]) {
      expect(addRequest("task", said)).toEqual({ kind: "event", message: said })
    }
    expect(addRequest("event", "ghi việc: mua bút")).toEqual({
      kind: "task",
      message: "ghi việc: mua bút",
    })
  })

  it("ten viec bat dau bang dong tu giong lenh thi van la ten viec", () => {
    for (const said of [
      "đặt vé tàu mai",
      "ghi âm buổi phỏng vấn thứ Ba",
      "thêm đường vào cà phê",
      "lên trường lấy lịch thi",
      "thêm giờ nghỉ vào lịch-trình.xlsx",
    ]) {
      expect(addRequest("task", said).message).toBe(`thêm việc ${said}`)
    }
  })
})

describe("readReply", () => {
  const choices = [{ label: "Lưu", action: "SAVE" as const, draftId: "d1" }]

  it("co nut thi la ban nhap", () => {
    expect(
      readReply([{ text: "Tôi sẽ thêm việc vào Inbox:", choices }])
    ).toEqual({ type: "draft", text: "Tôi sẽ thêm việc vào Inbox:", choices })
  })

  it("chi co chu thi la PIS hoi lai", () => {
    expect(readReply([{ text: "3h sáng hay 15h?" }])).toEqual({
      type: "ask",
      text: "3h sáng hay 15h?",
    })
  })

  it("co ham cua AI thi cau da bi doc thanh cau hoi", () => {
    expect(readReply([{ text: "Hôm nay còn 3 việc", fn: "TODAY" }])).toEqual({
      type: "question",
    })
    expect(readReply([])).toEqual({ type: "question" })
  })
})

describe("readAsQuestion", () => {
  it("chi loi cua AI moi la cau hoi", () => {
    expect(readAsQuestion(new ApiError(503, "", "AI_OFFLINE"))).toBe(true)
    expect(readAsQuestion(new ApiError(500, ""))).toBe(false)
    expect(readAsQuestion(new TypeError("mat mang"))).toBe(false)
  })
})

describe("isSaved", () => {
  it("phan biet da ghi voi ban nhap da het han", () => {
    expect(isSaved({ text: "Đã lưu.\n• Nộp báo cáo" })).toBe(true)
    expect(isSaved({ text: "Bản này không còn: đã để quá 15 phút" })).toBe(
      false
    )
  })
})
