-- V12__reminder_note.sql
-- Loi dan (SRS R13): dieu chu muon thay trong tin nhac. Tach khoi "description" vi tin nhac nam tren may chu cua
-- Telegram: mo ta khong bao gio roi PIS, con loi dan la cau chu co y cho gui.

ALTER TABLE core.task ADD COLUMN "reminder_note" varchar(500);
ALTER TABLE core.calendar_event ADD COLUMN "reminder_note" varchar(500);

COMMENT ON COLUMN core.task."reminder_note" IS 'loi dan, hien trong moi tin nhac cua task (R13)';
COMMENT ON COLUMN core.calendar_event."reminder_note" IS 'loi dan, hien trong moi tin nhac cua su kien (R13)';
