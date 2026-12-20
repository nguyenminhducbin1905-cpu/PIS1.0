package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.goal.GoalResponse;
import dh13c4.minhduc.backend.goal.GoalService;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskDue;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskSnapshot;
import dh13c4.minhduc.backend.today.TodayRules.Placement;
import dh13c4.minhduc.backend.today.TodayRules.Result;
import dh13c4.minhduc.backend.today.TodayRules.Section;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ghep du lieu cho trang Hom nay (SRS T1 den T8). Moi quyet dinh "task nao o muc nao" nam o {@link TodayRules}; lop
 * nay chi doc DB va dung lai cac phan co san: agenda cua {@link EventService} cho su kien hom nay (E6), doc task va
 * dung phan hoi task qua {@link TaskSnapshotReader} (dung chung voi Lich), tien do Goal cua {@link GoalService} (R9).
 */
@Service
public class TodayService {

    private final TaskSnapshotReader snapshots;
    private final EventService eventService;
    private final GoalService goalService;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public TodayService(
            TaskSnapshotReader snapshots,
            EventService eventService,
            GoalService goalService,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.snapshots = snapshots;
        this.eventService = eventService;
        this.goalService = goalService;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public TodayResponse today() {
        ZoneId zone = accountTimeZone.current();
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, zone);

        TaskSnapshot snapshot = snapshots.read();
        List<AgendaItemResponse> todayEvents = eventService.agenda(today, today).days().getFirst().items();
        List<TodayRules.EventRow> eventRows = todayEvents.stream()
                .map(item -> new TodayRules.EventRow(item.event().id(), item.event().taskId()))
                .toList();

        Result result = TodayRules.classify(snapshot.rows(), eventRows, now, zone);
        Map<Long, TodayTaskResponse> taskOf = snapshots.describe(
                snapshot,
                result.placements().stream()
                        .map(placement -> new TaskDue(
                                placement.taskId(),
                                placement.effectiveDueAt(),
                                placement.dueSource(),
                                placement.overdue()))
                        .toList(),
                zone);

        return new TodayResponse(
                zone.getId(),
                today,
                LocalTime.ofInstant(now, zone).truncatedTo(ChronoUnit.MINUTES),
                events(todayEvents, result, taskOf, snapshot.byId()),
                section(result, Section.OVERDUE, taskOf),
                section(result, Section.DUE_TODAY, taskOf),
                nextDays(result, taskOf),
                section(result, Section.IN_PROGRESS, taskOf),
                activeGoals(),
                result.doneInWindow());
    }

    /** T6: moi su kien hom nay theo thu tu agenda, kem task dang hien trong no hoac ten task gan voi no. */
    private static List<TodayEventResponse> events(
            List<AgendaItemResponse> todayEvents,
            Result result,
            Map<Long, TodayTaskResponse> taskOf,
            Map<Long, Task> byId) {
        Map<Long, Long> taskOfEvent = result.in(Section.EVENT).stream()
                .collect(Collectors.toMap(Placement::eventId, Placement::taskId));
        List<TodayEventResponse> responses = new ArrayList<>();
        for (AgendaItemResponse item : todayEvents) {
            Long shownTaskId = taskOfEvent.get(item.event().id());
            if (shownTaskId != null) {
                responses.add(new TodayEventResponse(item, taskOf.get(shownTaskId), null, null));
                continue;
            }
            Task linked = item.event().taskId() == null ? null : byId.get(item.event().taskId());
            responses.add(new TodayEventResponse(
                    item, null, linked == null ? null : linked.getTitle(), linked == null ? null : linked.getStatus()));
        }
        return responses;
    }

    private static List<TodayTaskResponse> section(
            Result result, Section section, Map<Long, TodayTaskResponse> taskOf) {
        return result.in(section).stream().map(placement -> taskOf.get(placement.taskId())).toList();
    }

    /** Muc 7 ngay toi gom theo ngay cua han hieu luc; thu tu da sap trong TodayRules. */
    private static List<TodayDayResponse> nextDays(Result result, Map<Long, TodayTaskResponse> taskOf) {
        Map<LocalDate, List<TodayTaskResponse>> byDate = new LinkedHashMap<>();
        for (Placement placement : result.in(Section.NEXT_DAYS)) {
            TodayTaskResponse task = taskOf.get(placement.taskId());
            byDate.computeIfAbsent(task.effectiveDueDate(), date -> new ArrayList<>()).add(task);
        }
        return byDate.entrySet().stream()
                .map(entry -> new TodayDayResponse(entry.getKey(), List.copyOf(entry.getValue())))
                .toList();
    }

    /** T8: Goal ACTIVE kem tien do R9, cung thu tu voi trang Goal. */
    private List<GoalResponse> activeGoals() {
        return goalService.list().stream().filter(goal -> goal.status() == WorkStatus.ACTIVE).toList();
    }
}
