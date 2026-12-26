package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Phan Claude cua trang Tro ly (SRS H9).
 *
 * @param enabled app.claude.enabled; tat thi giao dien an nut Hoi Claude
 * @param requests cac lan da gui gan day, moi nhat truoc
 */
public record ClaudeHistoryResponse(
        @NotNull Boolean enabled, @NotNull Integer sendsLeft, @NotNull List<ClaudeRequestResponse> requests) {
}
