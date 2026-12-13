package dh13c4.minhduc.backend.task;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * Du lieu tra ve cua Task. Truong luon co danh dau @NotNull; truong tuy chon de trong thi khong xuat hien.
 * projectId vang mat = Inbox. hasEligibleSubtasks = true nghia la status va progress cua task nay do cac
 * subtask quyet dinh (chi doc), giao dien nen khoa o nhap tay.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaskResponse(
        @NotNull Long id,
        Long projectId,
        Long parentTaskId,
        @NotNull String title,
        String description,
        @NotNull TaskStatus status,
        @NotNull Priority priority,
        @NotNull Integer progress,
        Integer estimatedMinutes,
        Integer actualMinutes,
        Instant dueAt,
        Instant completedAt,
        Instant cancelledAt,
        @NotNull List<Long> tagIds,
        @NotNull Boolean hasEligibleSubtasks,
        @NotNull Instant createdAt,
        @NotNull Instant updatedAt) {

    static TaskResponse from(Task task, boolean hasEligibleSubtasks) {
        return new TaskResponse(
                task.getId(),
                task.getProjectId(),
                task.getParentTaskId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getProgress(),
                task.getEstimatedMinutes(),
                task.getActualMinutes(),
                task.getDueAt(),
                task.getCompletedAt(),
                task.getCancelledAt(),
                task.getTagIds().stream().sorted().toList(),
                hasEligibleSubtasks,
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
