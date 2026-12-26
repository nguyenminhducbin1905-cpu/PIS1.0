package dh13c4.minhduc.backend.task;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Du lieu tra ve cua Task. Truong luon co danh dau @NotNull; truong tuy chon de trong thi khong xuat hien.
 * projectId vang mat = Inbox. hasEligibleSubtasks = true nghia la status va progress cua task nay do cac
 * subtask quyet dinh (chi doc), giao dien nen khoa o nhap tay.
 *
 * <p>blockedByTaskId va blockedByTitle la task ma task nay phai cho. blocked = true khi task nay dang mo va task
 * chan con mo; day chi la co hien thi (tinh khi doc), khong ep buoc luat trang thai.
 *
 * <p>dueLocalDate la ngay cua dueAt theo mui gio tai khoan (app_user.timezone), do may chu tinh, de giao dien khong
 * phai dung mui gio cua trinh duyet (nut chon nhanh nhac viec, lich; SRS R12, E2).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TaskResponse(
        @NotNull Long id,
        Long projectId,
        Long parentTaskId,
        Long blockedByTaskId,
        String blockedByTitle,
        @NotNull Boolean blocked,
        @NotNull String title,
        String description,
        String reminderNote,
        @NotNull TaskStatus status,
        @NotNull Priority priority,
        @NotNull Integer progress,
        Integer estimatedMinutes,
        Integer actualMinutes,
        Instant dueAt,
        LocalDate dueLocalDate,
        Instant completedAt,
        Instant cancelledAt,
        @NotNull List<Long> tagIds,
        @NotNull Boolean hasEligibleSubtasks,
        @NotNull Instant createdAt,
        @NotNull Instant updatedAt) {

    /**
     * @param blocker task chan task nay, hoac null neu khong bi chan
     * @param zone mui gio tai khoan, de tinh dueLocalDate
     */
    static TaskResponse from(Task task, boolean hasEligibleSubtasks, Task blocker, ZoneId zone) {
        boolean blocked = blocker != null && task.getStatus().isOpen() && blocker.getStatus().isOpen();
        return new TaskResponse(
                task.getId(),
                task.getProjectId(),
                task.getParentTaskId(),
                task.getBlockedByTaskId(),
                blocker == null ? null : blocker.getTitle(),
                blocked,
                task.getTitle(),
                task.getDescription(),
                task.getReminderNote(),
                task.getStatus(),
                task.getPriority(),
                task.getProgress(),
                task.getEstimatedMinutes(),
                task.getActualMinutes(),
                task.getDueAt(),
                task.getDueAt() == null ? null : task.getDueAt().atZone(zone).toLocalDate(),
                task.getCompletedAt(),
                task.getCancelledAt(),
                task.getTagIds().stream().sorted().toList(),
                hasEligibleSubtasks,
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
