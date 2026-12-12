package dh13c4.minhduc.backend.goal;

import com.fasterxml.jackson.annotation.JsonInclude;
import dh13c4.minhduc.backend.work.WorkStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Du lieu tra ve cua Goal. Truong luon co danh dau @NotNull de kieu phia frontend khong bi "?";
 * truong tuy chon de trong thi khong xuat hien trong JSON. progress vang mat nghia la "chua co tien do".
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GoalResponse(
        @NotNull Long id,
        @NotNull String name,
        String description,
        @NotNull WorkStatus status,
        LocalDate startDate,
        LocalDate dueDate,
        Instant completedAt,
        Integer progress,
        @NotNull Instant createdAt,
        @NotNull Instant updatedAt) {

    static GoalResponse from(Goal goal, Integer progress) {
        return new GoalResponse(
                goal.getId(),
                goal.getName(),
                goal.getDescription(),
                goal.getStatus(),
                goal.getStartDate(),
                goal.getDueDate(),
                goal.getCompletedAt(),
                progress,
                goal.getCreatedAt(),
                goal.getUpdatedAt());
    }
}
