package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskService;
import dh13c4.minhduc.backend.today.TodayRules.DueSource;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Doc task cho {@link TodayRules} va dung phan hoi task, dung chung cho trang Hom nay va han task tren Lich (SRS T3,
 * T4, T11) de hai noi khong lech nhau. Goi trong transaction cua noi dung.
 */
@Component
class TaskSnapshotReader {

    /** Moi task (ke ca da dong, subtask da huy) va dong tuong ung cho TodayRules. */
    record TaskSnapshot(Map<Long, Task> byId, List<TodayRules.TaskRow> rows) {
    }

    /** Han hieu luc cua mot task can hien (ket qua cua TodayRules). */
    record TaskDue(Long taskId, Instant effectiveDueAt, DueSource dueSource, boolean overdue) {
    }

    private final TaskRepository tasks;
    private final ProjectRepository projects;
    private final GoalRepository goals;
    private final TaskService taskService;

    TaskSnapshotReader(
            TaskRepository tasks, ProjectRepository projects, GoalRepository goals, TaskService taskService) {
        this.tasks = tasks;
        this.projects = projects;
        this.goals = goals;
        this.taskService = taskService;
    }

    /** Doc het task: can ca task da dong va subtask da huy de xac dinh la (R1); 1.0 chi co mot tai khoan. */
    TaskSnapshot read() {
        List<Task> all = tasks.findAll();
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
        return new TaskSnapshot(
                all.stream().collect(Collectors.toMap(Task::getId, Function.identity())), rows);
    }

    /**
     * Phan hoi cho cac task can hien, theo id: task giong het task o trang Task, han hieu luc theo mui gio tai khoan,
     * ten task cha neu la subtask.
     */
    Map<Long, TodayTaskResponse> describe(TaskSnapshot snapshot, List<TaskDue> dues, ZoneId zone) {
        List<Task> shown = dues.stream().map(due -> snapshot.byId().get(due.taskId())).toList();
        Map<Long, TaskResponse> responses = taskService.toResponses(shown).stream()
                .collect(Collectors.toMap(TaskResponse::id, Function.identity()));
        Map<Long, TodayTaskResponse> described = new LinkedHashMap<>();
        for (TaskDue due : dues) {
            Task task = snapshot.byId().get(due.taskId());
            Task parent = task.getParentTaskId() == null ? null : snapshot.byId().get(task.getParentTaskId());
            LocalDateTime local = due.effectiveDueAt() == null
                    ? null
                    : EventTimes.toLocalDateTime(due.effectiveDueAt(), zone);
            described.put(due.taskId(), new TodayTaskResponse(
                    responses.get(due.taskId()),
                    due.effectiveDueAt(),
                    local == null ? null : local.toLocalDate(),
                    local == null ? null : local.toLocalTime(),
                    due.dueSource(),
                    parent == null ? null : parent.getTitle(),
                    due.overdue()));
        }
        return described;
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
}
