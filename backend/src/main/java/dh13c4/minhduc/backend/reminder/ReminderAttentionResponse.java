package dh13c4.minhduc.backend.reminder;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Nhac can nguoi dung chu y, cho hai banner (SRS R12). failed: moi nhac FAILED, moi nhat truoc. skippedLate: nhac bo
 * qua vi qua gio (LATE) trong 48 gio qua; nhac TARGET_CLOSED khong co o day.
 */
public record ReminderAttentionResponse(
        @NotNull List<ReminderAttentionItem> failed, @NotNull List<ReminderAttentionItem> skippedLate) {
}
