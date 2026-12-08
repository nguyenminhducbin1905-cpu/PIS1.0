-- V2__task_state_guards.sql
-- Them task.cancelled_at va 3 CHECK noi trang thai voi moc thoi gian (SRS A4, luat R3, R4).
-- Ket hop voi CHECK cu ck_task_done_progress: DONE khi va chi khi progress = 100.
-- Neu bang task da co dong vi pham thi ADD CONSTRAINT se bao loi: kiem tra truoc (xem README),
-- khong dien tam moc thoi gian vi dien theo doan la bia ra du lieu hanh vi.

ALTER TABLE core.task ADD COLUMN "cancelled_at" timestamptz;

ALTER TABLE core.task
  ADD CONSTRAINT ck_task_completed_at  CHECK ((status = 'DONE') = (completed_at IS NOT NULL)),
  ADD CONSTRAINT ck_task_cancelled_at  CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL)),
  ADD CONSTRAINT ck_task_full_progress CHECK (progress < 100 OR status = 'DONE');

COMMENT ON COLUMN core.task."cancelled_at" IS 'thoi diem bi Huy; co khi va chi khi status = CANCELLED';
