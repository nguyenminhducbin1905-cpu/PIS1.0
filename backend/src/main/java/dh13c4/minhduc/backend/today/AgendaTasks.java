package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.event.AgendaTaskResponse;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskDue;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskSnapshot;
import dh13c4.minhduc.backend.today.TodayRules.DayDue;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Them han task vao agenda (SRS T11): moi ngay co them danh sach task co han hieu luc trong ngay do, theo dung luat
 * cua trang Hom nay ({@link TodayRules#dueByDay}). Agenda su kien giu nguyen.
 */
@Service
public class AgendaTasks {

    private final TaskSnapshotReader snapshots;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public AgendaTasks(TaskSnapshotReader snapshots, AccountTimeZone accountTimeZone, Clock clock) {
        this.snapshots = snapshots;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AgendaResponse withDueTasks(AgendaResponse agenda) {
        ZoneId zone = accountTimeZone.current();
        TaskSnapshot snapshot = snapshots.read();
        Map<LocalDate, List<TodayRules.EventRow>> eventsByDay = agenda.days().stream()
                .collect(Collectors.toMap(
                        AgendaDayResponse::date,
                        day -> day.items().stream()
                                .map(item -> new TodayRules.EventRow(item.event().id(), item.event().taskId()))
                                .toList()));
        Map<LocalDate, List<DayDue>> dueByDay = TodayRules.dueByDay(
                snapshot.rows(), eventsByDay, agenda.from(), agenda.to(), clock.instant(), zone);

        List<DayDue> all = dueByDay.values().stream().flatMap(List::stream).toList();
        Map<Long, TodayTaskResponse> described = snapshots.describe(
                snapshot,
                all.stream()
                        .map(due -> new TaskDue(due.taskId(), due.effectiveDueAt(), due.dueSource(), due.overdue()))
                        .toList(),
                zone);

        List<AgendaDayResponse> days = agenda.days().stream()
                .map(day -> day.withTasks(dueByDay.getOrDefault(day.date(), List.of()).stream()
                        .map(due -> new AgendaTaskResponse(described.get(due.taskId()), due.eventId()))
                        .toList()))
                .toList();
        return new AgendaResponse(agenda.timezone(), agenda.today(), agenda.from(), agenda.to(), days);
    }
}
