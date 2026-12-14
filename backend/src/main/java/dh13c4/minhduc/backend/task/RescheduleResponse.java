package dh13c4.minhduc.backend.task;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Mot dong lich su doi han. oldDueAt vang mat = truoc do chua co han (lan dat dau tien);
 * newDueAt vang mat = bo han. "Doi han" theo nghia thong ke la dong co ca hai moc.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RescheduleResponse(
        @NotNull Long id,
        Instant oldDueAt,
        Instant newDueAt,
        String reason,
        @NotNull RescheduleSource source,
        @NotNull Instant createdAt) {

    static RescheduleResponse from(TaskRescheduleHistory row) {
        return new RescheduleResponse(
                row.getId(), row.getOldDueAt(), row.getNewDueAt(), row.getReason(), row.getSource(),
                row.getCreatedAt());
    }
}
