package dh13c4.minhduc.backend.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

/** Mot lan da gui cho Claude (SRS H9): dung nhung gi da gui, va cau tra loi hoac ly do hong. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ClaudeRequestResponse(
        @NotNull Long id,
        @NotNull String question,
        @NotNull String context,
        @NotNull ClaudeStatus status,
        String answer,
        @NotNull Boolean answerCut,
        String model,
        Integer tokensIn,
        Integer tokensOut,
        BigDecimal usd,
        ClaudeFailure failure,
        String failureDetail,
        Instant sentAt) {

    static ClaudeRequestResponse from(ClaudeRequest request) {
        return new ClaudeRequestResponse(
                request.getId(),
                request.getQuestion(),
                request.getContext(),
                request.getStatus(),
                request.getAnswer(),
                request.isAnswerCut(),
                request.getModel(),
                request.getTokensIn(),
                request.getTokensOut(),
                request.getUsd(),
                request.getFailure(),
                request.getFailureDetail(),
                request.getSentAt());
    }
}
