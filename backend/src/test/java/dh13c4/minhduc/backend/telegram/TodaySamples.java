package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.event.EventResponse;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayEventResponse;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayRules.DueSource;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

/** Du lieu mau tu bia cho cac test chu cua tin Telegram: mot trang Hom nay ngay 23/12/2026 luc 19:05. */
final class TodaySamples {

    /** Thu Tu. */
    static final LocalDate TODAY = LocalDate.of(2026, 12, 23);

    private TodaySamples() {
    }

    static TodayResponse page(
            List<TodayEventResponse> events,
            List<TodayTaskResponse> overdue,
            List<TodayTaskResponse> dueToday,
            List<TodayTaskResponse> inProgress) {
        return new TodayResponse("Asia/Ho_Chi_Minh", TODAY, LocalTime.of(19, 5), events, overdue, dueToday, List.of(),
                inProgress, List.of(), 12L);
    }

    static AgendaResponse agenda(AgendaDayResponse... days) {
        return new AgendaResponse("Asia/Ho_Chi_Minh", TODAY, TODAY.plusDays(1), TODAY.plusDays(7), List.of(days));
    }

    static AgendaItemResponse allDay(long id, String title) {
        return new AgendaItemResponse(event(id, title, true), null, null, false, false);
    }

    static AgendaItemResponse timed(
            long id, String title, String start, String end, boolean fromPreviousDay, boolean toNextDay) {
        return new AgendaItemResponse(
                event(id, title, false),
                start == null ? null : LocalTime.parse(start),
                end == null ? null : LocalTime.parse(end),
                fromPreviousDay,
                toNextDay);
    }

    static EventResponse event(long id, String title, boolean allDay) {
        return new EventResponse(id, title, "MO TA RIENG", "DIA DIEM RIENG", null, null, null, allDay, TODAY, TODAY,
                null, null, Instant.EPOCH, Instant.EPOCH);
    }

    static TodayTaskResponse due(TaskResponse task, LocalDate date, String time, String parentTitle) {
        return new TodayTaskResponse(task, at(date, time), date, LocalTime.parse(time),
                parentTitle == null ? DueSource.OWN : DueSource.PARENT, parentTitle, false);
    }

    static TodayTaskResponse late(TaskResponse task, LocalDate date, String time) {
        return new TodayTaskResponse(task, at(date, time), date, LocalTime.parse(time), DueSource.OWN, null, true);
    }

    static Instant at(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).toInstant(ZoneOffset.ofHours(7));
    }

    static TaskResponse high(String title) {
        return task(title, TaskStatus.TODO, 0, Priority.HIGH, null);
    }

    static TaskResponse task(String title, TaskStatus status, int progress) {
        return task(title, status, progress, Priority.MEDIUM, null);
    }

    static TaskResponse task(
            String title, TaskStatus status, int progress, Priority priority, String blockedBy) {
        return new TaskResponse(1L, null, null, blockedBy == null ? null : 9L, blockedBy, blockedBy != null, title,
                "MO TA RIENG", null, status, priority, progress, null, null, null, null, null, null, List.of(), false,
                Instant.EPOCH, Instant.EPOCH);
    }

    /** Cung trang do, luc khac trong ngay. */
    static TodayResponse atTime(TodayResponse page, String time) {
        return new TodayResponse(page.timezone(), page.today(), LocalTime.parse(time), page.events(), page.overdue(),
                page.dueToday(), page.nextDays(), page.inProgress(), page.activeGoals(), page.doneLast7Days());
    }
}
