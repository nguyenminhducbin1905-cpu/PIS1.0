package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Ban xem truoc (SRS H9): dung nhung gi se gui neu chu dong y, va chua gui gi. Moi dong cua context bo rieng duoc luc
 * gui, xem {@link ClaudeSendRequest}.
 *
 * @param tokens so token gui di, uoc tinh tai may
 * @param maxUsd chi phi cao nhat cua lan gui nay, khi Claude viet het so token cho phep
 */
public record ClaudePreviewResponse(
        @NotNull Long id,
        @NotNull String context,
        @NotNull String question,
        @NotNull Integer tokens,
        @NotNull BigDecimal maxUsd,
        @NotNull Integer sendsLeft) {
}
