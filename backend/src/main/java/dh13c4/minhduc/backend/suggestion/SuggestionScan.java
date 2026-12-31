package dh13c4.minhduc.backend.suggestion;

import dh13c4.minhduc.backend.dashboard.DashboardRules;
import dh13c4.minhduc.backend.dashboard.DashboardRules.RescheduleRow;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.DueTask;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.Found;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.Shown;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.TimedEvent;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRescheduleHistoryRepository;
import dh13c4.minhduc.backend.today.TaskSnapshotReader;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskSnapshot;
import dh13c4.minhduc.backend.today.TodayRules;
import dh13c4.minhduc.backend.today.TodayRules.EffectiveDue;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quet mot luot moi sang (SRS P3): doc viec, lich va lich su doi han, ap {@link SuggestionRules} roi ghi toi da ba de
 * xuat. Tin buoi sang goi ngay truoc khi soan. Chi doc viec va lich, khong sua gi.
 */
@Slf4j
@Service
public class SuggestionScan {

    private final SuggestionSettings settings;
    private final SuggestionRepository suggestions;
    private final TaskSnapshotReader snapshots;
    private final TaskRescheduleHistoryRepository reschedules;
    private final CalendarEventRepository events;
    private final OwnerAccount owner;

    public SuggestionScan(
            SuggestionSettings settings,
            SuggestionRepository suggestions,
            TaskSnapshotReader snapshots,
            TaskRescheduleHistoryRepository reschedules,
            CalendarEventRepository events,
            OwnerAccount owner) {
        this.settings = settings;
        this.suggestions = suggestions;
        this.snapshots = snapshots;
        this.reschedules = reschedules;
        this.events = events;
        this.owner = owner;
    }

    /** Hom nay da chon roi thi thoi: tin buoi sang gui lai vi loi thi dung dung cac de xuat do (P3). */
    @Transactional
    public void scan(Instant now) {
        if (settings.mode() == SuggestionMode.OFF) {
            return;
        }
        ZoneId zone = owner.zone();
        LocalDate today = LocalDate.ofInstant(now, zone);
        if (suggestions.existsBySuggestedOn(today)) {
            return;
        }
        LocalDate lastDay = today.plusDays(SuggestionRules.DAYS_AHEAD);
        TaskSnapshot snapshot = snapshots.read();
        Map<LocalDate, Integer> dueCounts = TodayRules.dueByDay(snapshot.rows(), Map.of(), today, lastDay, now, zone)
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, day -> day.getValue().size()));
        List<Found> found = SuggestionRules.detect(
                settings,
                dueTasks(snapshot, zone),
                dueCounts,
                timedEvents(now, EventTimes.startOfDay(lastDay.plusDays(1), zone), zone),
                today);
        List<Shown> shown = suggestions
                .findByModeAndSuggestedOnAfter(settings.mode(), today.minusDays(SuggestionRules.REST_DAYS)).stream()
                .map(last -> new Shown(last.getSituation(), last.getSuggestedOn(), last.getAnswer() != null))
                .toList();
        List<Found> chosen = SuggestionRules.choose(found, shown, today);
        suggestions.saveAll(chosen.stream().map(item -> suggestion(item, today)).toList());
        log.info("De xuat sang nay: chon {} trong {} dieu dang nhac", chosen.size(), found.size());
    }

    /** Cac viec giu han cua viec con mo (T3, T4): nam subtask cung lay han cua mot task cha thi chi co task cha. */
    private List<DueTask> dueTasks(TaskSnapshot snapshot, ZoneId zone) {
        Map<Long, Long> postponed = reschedules.findAll().stream()
                .map(row -> new RescheduleRow(
                        row.getTaskId(), row.getOldDueAt(), row.getNewDueAt(), row.getCreatedAt()))
                .filter(row -> DashboardRules.isPostponement(row, zone))
                .collect(Collectors.groupingBy(RescheduleRow::taskId, Collectors.counting()));
        Map<Long, Task> byId = snapshot.byId();
        return TodayRules.openDues(snapshot.rows()).values().stream()
                .map(EffectiveDue::ownerTaskId)
                .distinct()
                .map(byId::get)
                .map(task -> new DueTask(
                        task.getId(),
                        task.getTitle(),
                        task.getParentTaskId() == null ? null : byId.get(task.getParentTaskId()).getTitle(),
                        task.getPriority(),
                        EventTimes.toLocalDateTime(task.getDueAt(), zone),
                        postponed.getOrDefault(task.getId(), 0L).intValue()))
                .toList();
    }

    private List<TimedEvent> timedEvents(Instant from, Instant to, ZoneId zone) {
        return events.findOverlapping(from, to).stream()
                .filter(event -> !event.isAllDay())
                .map(event -> new TimedEvent(
                        event.getId(),
                        event.getTitle(),
                        EventTimes.toLocalDateTime(event.getStartAt(), zone),
                        EventTimes.toLocalDateTime(event.getEndAt(), zone)))
                .toList();
    }

    private Suggestion suggestion(Found item, LocalDate today) {
        Suggestion suggestion = new Suggestion();
        suggestion.setKind(item.kind());
        suggestion.setSituation(item.situation());
        suggestion.setSuggestedOn(today);
        suggestion.setMessage(item.message());
        suggestion.setMode(settings.mode());
        suggestion.setTaskId(item.taskId());
        suggestion.setEventId(item.eventId());
        suggestion.setOtherEventId(item.otherEventId());
        return suggestion;
    }
}
