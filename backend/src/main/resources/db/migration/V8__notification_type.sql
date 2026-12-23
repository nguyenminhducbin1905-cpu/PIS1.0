-- V8__notification_type.sql
-- Loai tin trong nhat ky gui (SRS QG4, A2, A4): REMINDER la tin nhac viec, DAILY_BRIEF la tin buoi sang. Nho cot nay ma
-- biet sang nay da gui tin buoi sang chua. Truoc V8 chi co tin nhac viec, nen REMINDER dung voi moi dong cu.

ALTER TABLE core.notification_log ADD COLUMN "type" varchar(20) NOT NULL DEFAULT 'REMINDER';

ALTER TABLE core.notification_log
  ADD CONSTRAINT ck_notification_type CHECK ("type" IN ('REMINDER','DAILY_BRIEF'));

COMMENT ON COLUMN core.notification_log."type" IS 'REMINDER: tin nhac viec (R12); DAILY_BRIEF: tin buoi sang (QG4)';
