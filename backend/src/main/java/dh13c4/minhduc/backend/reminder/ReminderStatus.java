package dh13c4.minhduc.backend.reminder;

/** Trang thai nhac viec (khop tung chu CHECK ck_reminder_status trong V6, SRS R12). Chi PENDING la con cho gui. */
public enum ReminderStatus {
    PENDING,
    SENT,
    FAILED,
    SKIPPED
}
