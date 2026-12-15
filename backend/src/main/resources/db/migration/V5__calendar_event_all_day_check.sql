-- V5__calendar_event_all_day_check.sql
-- Su kien ca ngay luon dai it nhat mot ngay (SRS E2, E3): end_at la 00:00 ngay sau ngay cuoi (loai tru),
-- nen end_at phai lon hon start_at. Su kien co gio van duoc dai 0 phut (CHECK cu end_at >= start_at).
-- DB khong kiem duoc moc dung nua dem theo mui gio tai khoan; phan do do bo test cua EventTimes bao ve.
-- Neu bang da co dong vi pham thi ADD CONSTRAINT se bao loi: kiem tra truoc (xem README).

ALTER TABLE core.calendar_event
  ADD CONSTRAINT ck_event_all_day_length CHECK (NOT is_all_day OR end_at > start_at);
