package dh13c4.minhduc.backend.today;

import com.fasterxml.jackson.annotation.JsonInclude;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.today.TodayRules.DueSource;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Mot task tren trang Hom nay (SRS T4). task giong het task o trang Task. Han hieu luc (han cua chinh task, hoac
 * cua task cha khi subtask khong co han) cho ca moc tuyet doi lan ngay gio theo mui gio tai khoan; vang mat khi task
 * khong co han. parentTitle co khi task la subtask. overdue = han hieu luc da qua.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TodayTaskResponse(
        @NotNull TaskResponse task,
        Instant effectiveDueAt,
        LocalDate effectiveDueDate,
        LocalTime effectiveDueTime,
        DueSource dueSource,
        String parentTitle,
        @NotNull Boolean overdue) {
}
