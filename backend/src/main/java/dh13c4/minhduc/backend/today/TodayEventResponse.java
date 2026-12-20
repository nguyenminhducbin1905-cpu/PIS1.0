package dh13c4.minhduc.backend.today;

import com.fasterxml.jackson.annotation.JsonInclude;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Mot su kien hom nay (SRS T6), giong mot muc cua agenda. task co khi su kien gan mot task dang hien tren trang (task
 * khong hien lai o muc khac). linkedTaskTitle, linkedTaskStatus co khi su kien gan task khong hien o day (da dong, la
 * task cha, trong khoi da dong, hoac da nam o su kien truoc): chi ghi ten, khong co nut.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TodayEventResponse(
        @NotNull AgendaItemResponse item,
        TodayTaskResponse task,
        String linkedTaskTitle,
        TaskStatus linkedTaskStatus) {
}
