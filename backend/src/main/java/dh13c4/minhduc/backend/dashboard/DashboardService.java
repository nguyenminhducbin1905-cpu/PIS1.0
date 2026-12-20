package dh13c4.minhduc.backend.dashboard;

import dh13c4.minhduc.backend.common.DateRanges;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.DayResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.FlowResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.OutcomesResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.PostponedTaskResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.PostponementsResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.ProjectOutcomesResponse;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.ClosedProjects;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskRescheduleHistoryRepository;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ghep du lieu cho trang Thong ke (SRS S1). Moi phep tinh nam o {@link DashboardRules}; lop nay chi doc DB, ap khoang
 * ngay va gan ten.
 */
@Service
public class DashboardService {

    /** Mac dinh: 7 ngay den hom nay (today - 6 den today), SRS S1. */
    static final int DEFAULT_DAYS = 7;

    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final GoalRepository goals;
    private final TaskRescheduleHistoryRepository reschedules;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public DashboardService(
            TaskRepository tasks,
            ProjectRepository projects,
            GoalRepository goals,
            TaskRescheduleHistoryRepository reschedules,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.tasks = tasks;
        this.projects = projects;
        this.goals = goals;
        this.reschedules = reschedules;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    /** from, to bao gom theo mui gio tai khoan; thieu ca hai thi 7 ngay den hom nay, thieu mot dau thi 7 ngay tu dau kia. */
    @Transactional(readOnly = true)
    public DashboardResponse dashboard(LocalDate requestedFrom, LocalDate requestedTo) {
        ZoneId zone = accountTimeZone.current();
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, zone);
        LocalDate to = requestedTo != null
                ? requestedTo
                : requestedFrom != null ? requestedFrom.plusDays(DEFAULT_DAYS - 1) : today;
        LocalDate from = requestedFrom != null ? requestedFrom : to.minusDays(DEFAULT_DAYS - 1);
        DateRanges.requireValid(from, to);

        List<Task> allTasks = tasks.findAll();
        List<Project> allProjects = projects.findAll();
        Set<Long> closedProjects = ClosedProjects.ids(allProjects, goals.findAll());
        Map<Long, Task> taskById = allTasks.stream().collect(Collectors.toMap(Task::getId, Function.identity()));
        Map<Long, Project> projectById =
                allProjects.stream().collect(Collectors.toMap(Project::getId, Function.identity()));

        List<DashboardRules.TaskRow> rows = allTasks.stream()
                .map(task -> new DashboardRules.TaskRow(
                        task.getId(),
                        task.getParentTaskId(),
                        task.getProjectId(),
                        task.getStatus(),
                        task.getDueAt(),
                        task.getCreatedAt(),
                        task.getCompletedAt(),
                        task.getCancelledAt(),
                        task.getProjectId() != null && closedProjects.contains(task.getProjectId())))
                .toList();
        List<DashboardRules.RescheduleRow> history = reschedules.findAll().stream()
                .map(row -> new DashboardRules.RescheduleRow(
                        row.getTaskId(), row.getOldDueAt(), row.getNewDueAt(), row.getCreatedAt()))
                .toList();
        Map<Long, String> projectNames =
                allProjects.stream().collect(Collectors.toMap(Project::getId, Project::getName));

        DashboardRules.Result result =
                DashboardRules.compute(rows, history, projectNames, from, to, now, zone);

        return new DashboardResponse(
                zone.getId(),
                today,
                LocalTime.ofInstant(now, zone).truncatedTo(ChronoUnit.MINUTES),
                from,
                to,
                flow(result.flow()),
                OutcomesResponse.from(result.outcomes()),
                result.projects().stream().map(row -> projectRow(row, projectById)).toList(),
                postponements(result.postponements(), taskById));
    }

    private static FlowResponse flow(DashboardRules.Flow flow) {
        return new FlowResponse(
                flow.days().stream().map(day -> new DayResponse(day.date(), day.done(), day.created())).toList(),
                flow.created(),
                flow.done(),
                flow.cancelled(),
                flow.net(),
                flow.openNow(),
                flow.openInClosedBlocks());
    }

    private static ProjectOutcomesResponse projectRow(
            DashboardRules.ProjectOutcomes row, Map<Long, Project> projectById) {
        Project project = row.projectId() == null ? null : projectById.get(row.projectId());
        return new ProjectOutcomesResponse(
                row.projectId(),
                project == null ? null : project.getName(),
                project != null && project.getStatus() != WorkStatus.ACTIVE,
                OutcomesResponse.from(row.outcomes()));
    }

    private static PostponementsResponse postponements(
            DashboardRules.Postponements postponements, Map<Long, Task> taskById) {
        List<PostponedTaskResponse> top = postponements.top().stream()
                .map(item -> {
                    Task task = taskById.get(item.taskId());
                    Task parent = task.getParentTaskId() == null ? null : taskById.get(task.getParentTaskId());
                    return new PostponedTaskResponse(
                            task.getId(), task.getTitle(), parent == null ? null : parent.getTitle(), item.count());
                })
                .toList();
        return new PostponementsResponse(postponements.count(), postponements.tasks(), top);
    }
}
