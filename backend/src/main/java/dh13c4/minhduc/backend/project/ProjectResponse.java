package dh13c4.minhduc.backend.project;

import com.fasterxml.jackson.annotation.JsonInclude;
import dh13c4.minhduc.backend.work.WorkStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

/** Du lieu tra ve cua Project; quy uoc giong GoalResponse (progress vang mat = chua co tien do). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProjectResponse(
        @NotNull Long id,
        Long goalId,
        @NotNull String name,
        String description,
        @NotNull WorkStatus status,
        LocalDate startDate,
        LocalDate dueDate,
        Instant completedAt,
        Integer progress,
        @NotNull Instant createdAt,
        @NotNull Instant updatedAt) {

    static ProjectResponse from(Project project, Integer progress) {
        return new ProjectResponse(
                project.getId(),
                project.getGoalId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                project.getStartDate(),
                project.getDueDate(),
                project.getCompletedAt(),
                progress,
                project.getCreatedAt(),
                project.getUpdatedAt());
    }
}
