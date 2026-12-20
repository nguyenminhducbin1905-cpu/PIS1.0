package dh13c4.minhduc.backend.reminder;

/** Ly do bo qua mot nhac (khop CHECK ck_reminder_skip_reason trong V6, SRS R12). */
public enum SkipReason {
    /** Qua cua so gui bu (may tat lau, doi vao qua khu). Hien tren banner vang 48 gio. */
    LATE,
    /** Task da DONE hoac CANCELLED, hoac Project, Goal chua no khong con ACTIVE luc gui. Khong hien banner. */
    TARGET_CLOSED
}
