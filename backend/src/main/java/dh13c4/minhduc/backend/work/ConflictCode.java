package dh13c4.minhduc.backend.work;

/**
 * Ma loi nghiep vu cho cac phan hoi 409 (xung dot voi luat hoac trang thai hien tai). Giao dien doc ma nay de
 * hien dung ly do; ten ma la hop dong API nen doi ten la thay doi giao dien.
 */
public enum ConflictCode {
    /** Xung dot chung, khong co ma rieng. */
    CONFLICT,
    /** Chuyen trang thai khong hop le cua Goal hoac Project. */
    INVALID_STATUS,
    GOAL_HAS_ACTIVE_PROJECTS,
    PROJECT_HAS_OPEN_TASKS,
    /** Goal da dong (COMPLETED hoac ARCHIVED): khong them hay mo lai viec mo ben duoi (R7). */
    GOAL_CLOSED,
    /** Project da dong (COMPLETED hoac ARCHIVED): khong them hay mo lai viec mo ben duoi (R7). */
    PROJECT_CLOSED,
    /** Task cha da CANCELLED: khong them hay mo lai subtask mo (R7). */
    PARENT_CANCELLED,
    /** Task co subtask khac CANCELLED: status va progress do subtask quyet dinh (R4). */
    PARENT_DERIVED,
    /** Subtask khong co subtask (chi mot cap, R2). */
    SUBTASK_DEPTH,
    /** Task da co dong con nen khong thanh subtask duoc (R2). */
    HAS_SUBTASKS,
    /** Task da CANCELLED chi mo lai duoc. */
    TASK_CANCELLED,
    NOT_REOPENABLE,
    NOT_CANCELABLE,
    /** Quan he chan tao vong cho nhau (thang, dai hoac ngam qua cha-con). */
    BLOCK_CYCLE,
    /** Task cha va subtask cua no khong chan nhau (cha von da cho cac con). */
    PARENT_CHILD_BLOCK,
    /** Chi gui lai duoc nhac dang FAILED (R12). */
    REMINDER_NOT_FAILED,
    /** Nut Hoi Claude dang tat (H9). */
    CLAUDE_DISABLED,
    /** Ban xem truoc de qua lau, du lieu co the da doi (H9). */
    CLAUDE_PREVIEW_EXPIRED,
    /** Het luot hoi Claude trong ngay (H9). */
    CLAUDE_DAILY_LIMIT
}
