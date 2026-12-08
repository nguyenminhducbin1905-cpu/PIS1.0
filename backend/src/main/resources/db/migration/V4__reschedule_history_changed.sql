-- V4__reschedule_history_changed.sql
-- Lich su doi han chi ghi khi hai moc khac nhau (SRS A4, luat R10): khong cho dong
-- co old_due_at = new_due_at hoac ca hai cung NULL.
-- Neu bang da co dong khong doi gi thi ADD CONSTRAINT se bao loi: kiem tra truoc (xem README).

ALTER TABLE core.task_reschedule_history
  ADD CONSTRAINT ck_reschedule_changed CHECK (old_due_at IS DISTINCT FROM new_due_at);
