package dh13c4.minhduc.backend.reminder;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;

/**
 * Mot nhac tren banner (SRS R12). Record rieng (khong long trong {@link ReminderAttentionResponse}) de schema OpenAPI
 * co ten ro rang cho giao dien.
 *
 * @param targetTitle tieu de task hoac su kien cua nhac
 * @param lastMessage noi dung dong nhat ky gan nhat (ly do loi cuoi), neu co
 * @param resendableInBulk nhac FAILED con trong cua so gui bu nen nut "Gui lai" hang loat gui lai no
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReminderAttentionItem(
        @NotNull ReminderResponse reminder,
        @NotNull String targetTitle,
        String lastMessage,
        @NotNull Boolean resendableInBulk) {
}
