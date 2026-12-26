package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;

/**
 * Mot nut duoi ban nhap thay doi (SRS TG9), chung cho trang Tro ly va Telegram.
 *
 * @param draftId ban nhap ma nut nay noi toi
 */
public record ChangeChoice(@NotNull String label, @NotNull Action action, @NotNull String draftId) {

    /** PICK: chon mot trong cac muc trung ten, moi hien ban nhap, chua ghi. SAVE la nut duy nhat ghi vao so. */
    public enum Action { PICK, SAVE, CANCEL }
}
