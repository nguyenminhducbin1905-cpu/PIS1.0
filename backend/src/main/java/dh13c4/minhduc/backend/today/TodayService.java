package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.goal.GoalResponse;
import dh13c4.minhduc.backend.goal.GoalService;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskService;
import dh13c4.minhduc.backend.today.TodayRules.Placement;
import dh13c4.minhduc.backend.today.TodayRules.Result;
import dh13c4.minhduc.backend.today.TodayRules.Section;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ghep du lieu cho trang Hom nay (SRS T1 den T8). Moi quyet dinh "task nao o muc nao" nam o {@link TodayRules}; lop
 * nay chi doc DB va dung lai cac phan co san: agenda cua {@link EventService} cho su kien hom nay (E6), phan hoi task
 * cua {@link TaskService}, tien do Goal cua {@link GoalService} (R9).
 */
@Service
public class TodayService {

    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final GoalRepository goals;
    private final TaskService taskService;
    private final EventService eventService;
    private final GoalService goalService;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public TodayService(
            TaskRepository tasks,
            ProjectRepository projects,
            GoalRepository goals,
            TaskService taskService,
            EventService eventService,
            GoalService goalService,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.tasks = tasks;
        this.projects = projects;
        this.goals = goals;
        this.taskService = taskService;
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

        // Doc het task: can ca task da dong va subtask da huy de xac dinh la (R1); 1.0 chi co mot tai khoan.
        List<Task> all = tasks.findAll();
        Map<Long, Task> byId = all.stream().collect(Collectors.toMap(Task::getId, Function.identity()));
        Set<Long> closedProjects = closedProjectIds();
        List<TodayRules.TaskRow> rows = all.stream()
                .map(task -> new TodayRules.TaskRow(
                        task.getId(),
                        task.getParentTaskId(),
                        task.getStatus(),
                        task.getPriority(),
                        task.getDueAt(),
                        task.getCompletedAt(),
                        task.getProjectId() != null && closedProjects.contains(task.getProjectId())))
                .toList();

        List<AgendaItemResponse> todayEvents = eventService.agenda(today, today).days().getFirst().items();
        List<TodayRules.EventRow> eventRows = todayEvents.stream()
                .map(item -> new TodayRules.EventRow(item.event().id(), item.event().taskId()))
                .toList();

        Result result = TodayRules.classify(rows, eventRows, now, zone);

        List<Task> shown = result.placements().stream().map(placement -> byId.get(placement.taskId())).toList();
        Map<Long, TaskResponse> responses = taskService.toResponses(shown).stream()
                .collect(Collectors.toMap(TaskResponse::id, Function.identity()));
        Map<Long, TodayTaskResponse> taskOf = new LinkedHashMap<>();
        for (Placement placement : result.placements()) {
            taskOf.put(placement.taskId(), toTaskResponse(placement, responses, byId, zone));
        }

        return new TodayResponse(
                zone.getId(),
                today,
                LocalTime.ofInstant(now, zone).truncatedTo(ChronoUnit.MINUTES),
                events(todayEvents, result, taskOf, byId),
                section(result, Section.OVERDUE, taskOf),
                section(result, Section.DUE_TODAY, taskOf),
                nextDays(result, taskOf),
                section(result, Section.IN_PROGRESS, taskOf),
                activeGoals(),
                result.doneInWindow());
    }

    /** R7: Project khong ACTIVE, hoac thuoc Goal khong ACTIVE (cung dinh nghia "dich da dong" cua R12). */
    private Set<Long> closedProjectIds() {
        Map<Long, WorkStatus> goalStatus = goals.findAll().stream()
                .collect(Collectors.toMap(Goal::getId, Goal::getStatus));
        return projects.findAll().stream()
                .filter(project -> project.getStatus() != WorkStatus.ACTIVE
                        || (project.getGoalId() != null
                                && goalStatus.getOrDefault(project.getGoalId(), WorkStatus.ACTIVE)
                                        != WorkStatus.ACTIVE))
                .map(Project::getId)
                .collect(Collectors.toSet());
    }

    private static TodayTaskResponse toTaskResponse(
            Placement placement, Map<Long, TaskResponse> responses, Map<Long, Task> byId, ZoneId zone) {
        Task task = byId.get(placement.taskId());
        Task parent = task.getParentTaskId() == null ? null : byId.get(task.getParentTaskId());
        LocalDateTime due = placement.effectiveDueAt() == null
                ? null
                : EventTimes.toLocalDateTime(placement.effectiveDueAt(), zone);
        return new TodayTaskResponse(
                responses.get(placement.taskId()),
                placement.effectiveDueAt(),
                due == null ? null : due.toLocalDate(),
                due == null ? null : due.toLocalTime(),
                placement.dueSource(),
                parent == null ? null : parent.getTitle(),
                placement.overdue());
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
