package dh13c4.minhduc.backend.task;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * Du lieu sua noi dung Task (PUT thay toan bo). Khong co status, progress (dung cac thao tac rieng, luat R3, R4)
 * va dueAt (luat R10). tagIds thay toan bo tap Tag; rong la go het.
 *
 * <p>Doi cha: parentTaskId khac gia tri hien tai thi gan hoac go cha (go cha thi dung projectId o day).
 * Task dang la subtask thi projectId bi bo qua vi luon theo cha. blockedByTaskId la task ma task nay phai cho;
 * rong la go chan (PUT thay toan bo).
 */
public record TaskUpdateRequest(
        Long projectId,
        Long parentTaskId,
        Long blockedByTaskId,
        @NotBlank @Size(max = 255) String title,
        String description,
        @Size(max = 500) String reminderNote,
        @NotNull Priority priority,
        @Min(0) Integer estimatedMinutes,
        @Min(0) Integer actualMinutes,
        Set<Long> tagIds) {
}
