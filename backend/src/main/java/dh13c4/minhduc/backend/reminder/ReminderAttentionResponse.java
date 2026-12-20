package dh13c4.minhduc.backend.reminder;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Nhac can nguoi dung chu y, cho hai banner (SRS R12). failed: moi nhac FAILED, moi nhat truoc. skippedLate: nhac bo
 * qua vi qua gio (LATE) trong 48 gio qua; nhac TARGET_CLOSED khong co o day.
 */
public record ReminderAttentionResponse(@NotNull List<Item> failed, @NotNull List<Item> skippedLate) {

    /**
     * @param targetTitle tieu de task hoac su kien cua nhac
     * @param lastMessage noi dung dong nhat ky gan nhat (ly do loi cuoi), neu co
     * @param resendableInBulk nhac FAILED con trong cua so gui bu nen nut "Gui lai" hang loat gui lai no
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            @NotNull ReminderResponse reminder,
            @NotNull String targetTitle,
            String lastMessage,
            @NotNull Boolean resendableInBulk) {
    }
}
