-- V7__reminder_before_due.sql
-- Nhac tu dong truoc han cua task (SRS R12, A2, A4): them minutes_before_due. Co gia tri: nhac do may chu tu tao,
-- gio nhac = han hien tai tru so phut nay. Rong: nhac gio tuyet doi nhu truoc V7.

ALTER TABLE core.reminder ADD COLUMN "minutes_before_due" int;

ALTER TABLE core.reminder
  ADD CONSTRAINT ck_reminder_minutes_before_due
  CHECK (minutes_before_due IS NULL OR (minutes_before_due > 0 AND task_id IS NOT NULL));

-- Moi task toi da mot nhac tu dong.
CREATE UNIQUE INDEX uq_reminder_before_due_task ON core.reminder ("task_id") WHERE minutes_before_due IS NOT NULL;

COMMENT ON COLUMN core.reminder."minutes_before_due" IS 'nhac tu dong cua task: so phut truoc han hien tai; rong la nhac gio tuyet doi (R12)';

-- Tao san cho cac task dang mo co han rieng con hon 60 phut; cac cot khac theo mac dinh (TELEGRAM, PENDING).
INSERT INTO core.reminder ("task_id", "remind_at", "minutes_before_due")
SELECT task_id, due_at - interval '60 minutes', 60
FROM core.task
WHERE status IN ('TODO', 'IN_PROGRESS') AND due_at > now() + interval '60 minutes';
