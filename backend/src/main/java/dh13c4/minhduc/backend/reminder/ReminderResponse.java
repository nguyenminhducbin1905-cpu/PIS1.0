package dh13c4.minhduc.backend.reminder;

import com.fasterxml.jackson.annotation.JsonInclude;
import dh13c4.minhduc.backend.event.EventTimes;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Du lieu tra ve cua nhac viec. date, time la gio nhac goc theo mui gio tai khoan; remindAt la moc tuyet doi luu trong
 * DB, de tham chieu. taskId hoac eventId: dung mot trong hai. minutesBeforeDue chi co o nhac tu dong truoc han cua task.
 * Truong tuy chon de trong thi khong xuat hien.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReminderResponse(
        @NotNull Long id,
        Long taskId,
        Long eventId,
        @NotNull LocalDate date,
        @NotNull LocalTime time,
        @NotNull Instant remindAt,
        @NotNull ReminderStatus status,
        @NotNull Integer attempts,
        Instant nextAttemptAt,
        Instant finishedAt,
        SkipReason skipReason,
        Integer minutesBeforeDue) {

    static ReminderResponse from(Reminder reminder, ZoneId zone) {
        LocalDateTime local = EventTimes.toLocalDateTime(reminder.getRemindAt(), zone);
        return new ReminderResponse(
                reminder.getId(),
                reminder.getTaskId(),
                reminder.getEventId(),
                local.toLocalDate(),
                local.toLocalTime(),
                reminder.getRemindAt(),
                reminder.getStatus(),
                reminder.getAttempts(),
                reminder.getNextAttemptAt(),
                reminder.getFinishedAt(),
                reminder.getSkipReason(),
                reminder.getMinutesBeforeDue());
    }
}
