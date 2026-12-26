package dh13c4.minhduc.backend.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Du lieu tra ve cua su kien. startDate..endTime la gio dia phuong theo mui gio tai khoan (endDate BAO GOM);
 * startAt, endAt la moc tuyet doi luu trong DB (endAt LOAI TRU), de tham chieu. Ca ngay thi khong co gio.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EventResponse(
        @NotNull Long id,
        @NotNull String title,
        String description,
        String location,
        String reminderNote,
        Long projectId,
        Long taskId,
        @NotNull Boolean allDay,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        LocalTime startTime,
        LocalTime endTime,
        @NotNull Instant startAt,
        @NotNull Instant endAt) {

    static EventResponse from(CalendarEvent event, ZoneId zone) {
        EventTimes.LocalSpan local = EventTimes.toLocal(
                new EventTimes.Span(event.getStartAt(), event.getEndAt()), event.isAllDay(), zone);
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getLocation(),
                event.getReminderNote(),
                event.getProjectId(),
                event.getTaskId(),
                event.isAllDay(),
                local.startDate(),
                local.endDate(),
                local.startTime(),
                local.endTime(),
                event.getStartAt(),
                event.getEndAt());
    }
}
