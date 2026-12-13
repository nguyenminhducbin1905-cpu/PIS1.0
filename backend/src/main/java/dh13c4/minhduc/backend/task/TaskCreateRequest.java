package dh13c4.minhduc.backend.task;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Set;

/**
 * Du lieu tao Task. Task moi luon la TODO, progress 0. dueAt chi dat duoc luc tao (luat R10);
 * doi han sau do di qua thao tac doi han rieng (lat B2).
 * Co parentTaskId thi la subtask: project luon theo cha, projectId trong request bi bo qua (R2).
 * projectId va parentTaskId deu rong = Inbox.
 */
public record TaskCreateRequest(
        Long projectId,
        Long parentTaskId,
        @NotBlank @Size(max = 255) String title,
        String description,
        Priority priority,
        @Min(0) Integer estimatedMinutes,
        @Min(0) Integer actualMinutes,
        Instant dueAt,
        Set<Long> tagIds) {
}
