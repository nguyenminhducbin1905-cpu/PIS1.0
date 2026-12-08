-- V3__goal_project_completed_at.sql
-- Them completed_at cho goal va project (SRS A2, A4, luat R8).
-- CHECK 3 trang thai: COMPLETED thi co moc; ACTIVE thi khong; ARCHIVED tuy (giu moc neu
-- hoan thanh roi cat di), de "hoan thanh roi cat" khong lam mat ngay hoan thanh.
-- Neu da co dong COMPLETED thi ADD CONSTRAINT se bao loi: kiem tra truoc (xem README).

ALTER TABLE core.goal    ADD COLUMN "completed_at" timestamptz;
ALTER TABLE core.project ADD COLUMN "completed_at" timestamptz;

ALTER TABLE core.goal
  ADD CONSTRAINT ck_goal_completed_at CHECK (
    (status = 'COMPLETED' AND completed_at IS NOT NULL)
    OR status = 'ARCHIVED'
    OR (status = 'ACTIVE' AND completed_at IS NULL)
  );

ALTER TABLE core.project
  ADD CONSTRAINT ck_project_completed_at CHECK (
    (status = 'COMPLETED' AND completed_at IS NOT NULL)
    OR status = 'ARCHIVED'
    OR (status = 'ACTIVE' AND completed_at IS NULL)
  );
