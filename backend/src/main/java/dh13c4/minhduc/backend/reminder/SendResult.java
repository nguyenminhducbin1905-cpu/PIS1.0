package dh13c4.minhduc.backend.reminder;

import dh13c4.minhduc.backend.reminder.ReminderRules.AttemptResult;
import java.time.Duration;

/**
 * Ket qua mot lan gui qua kenh. detail la ly do loi, ghi vao nhat ky va hien tren banner; KHONG BAO GIO chua bot token
 * hay URL co token (SRS R12). retryAfter chi co khi kenh yeu cau cho (Telegram 429).
 */
public record SendResult(AttemptResult result, String detail, Duration retryAfter) {

    public boolean isDelivered() {
        return result == AttemptResult.DELIVERED;
    }

    public static SendResult delivered() {
        return new SendResult(AttemptResult.DELIVERED, null, null);
    }

    public static SendResult permanentError(String detail) {
        return new SendResult(AttemptResult.PERMANENT_ERROR, detail, null);
    }

    public static SendResult transientError(String detail, Duration retryAfter) {
        return new SendResult(AttemptResult.TRANSIENT_ERROR, detail, retryAfter);
    }

    public static SendResult internalError(String detail) {
        return new SendResult(AttemptResult.INTERNAL_ERROR, detail, null);
    }
}
