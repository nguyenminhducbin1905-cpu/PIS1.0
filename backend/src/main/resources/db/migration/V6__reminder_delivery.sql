-- V6__reminder_delivery.sql
-- Trang thai gui cua nhac viec (SRS R12, A2, A4): them SKIPPED, bon cot theo doi lan gui, CHECK noi trang thai
-- voi moc thoi gian va ly do bo qua. notification_log chi them SKIPPED vao CHECK, khong them cot.
-- Nhu V2: KHONG dien tam finished_at cho dong cu (dien theo doan la bia ra du lieu hanh vi). Neu bang reminder
-- da co dong khac PENDING thi ADD CONSTRAINT se bao loi: kiem tra truoc (xem README).

ALTER TABLE core.reminder
  ADD COLUMN "attempts" int NOT NULL DEFAULT 0,
  ADD COLUMN "next_attempt_at" timestamptz,
  ADD COLUMN "finished_at" timestamptz,
  ADD COLUMN "skip_reason" varchar(20);

-- Doi danh sach trang thai: bo CHECK cu roi tao lai cung ten (ten la thu test va thong bao loi dua vao).
ALTER TABLE core.reminder DROP CONSTRAINT ck_reminder_status;

ALTER TABLE core.reminder
  ADD CONSTRAINT ck_reminder_status      CHECK (status IN ('PENDING','SENT','FAILED','SKIPPED')),
  ADD CONSTRAINT ck_reminder_attempts    CHECK (attempts >= 0),
  ADD CONSTRAINT ck_reminder_finished_at CHECK ((status = 'PENDING') = (finished_at IS NULL)),
  ADD CONSTRAINT ck_reminder_skip_reason CHECK (skip_reason IN ('LATE','TARGET_CLOSED')),
  ADD CONSTRAINT ck_reminder_skipped     CHECK ((status = 'SKIPPED') = (skip_reason IS NOT NULL));

ALTER TABLE core.notification_log DROP CONSTRAINT ck_notification_status;

ALTER TABLE core.notification_log
  ADD CONSTRAINT ck_notification_status CHECK (status IN ('SENT','FAILED','SKIPPED'));

COMMENT ON COLUMN core.reminder."remind_at" IS 'gio nhac goc; chi doi khi doi han task hoac doi gio su kien (R12)';
COMMENT ON COLUMN core.reminder."attempts" IS 'so lan da thu gui';
COMMENT ON COLUMN core.reminder."next_attempt_at" IS 'luc thu tiep (thu lai hoac Gui lai); rong thi theo remind_at';
COMMENT ON COLUMN core.reminder."finished_at" IS 'luc roi PENDING; rong khi va chi khi PENDING';
COMMENT ON COLUMN core.reminder."skip_reason" IS 'LATE hoac TARGET_CLOSED; co khi va chi khi SKIPPED';
COMMENT ON COLUMN core.notification_log."sent_at" IS 'thoi diem ghi dong nhat ky (ca dong FAILED, SKIPPED)';
