package dh13c4.minhduc.backend.project;

import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.task.ProgressService;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkDates;
import dh13c4.minhduc.backend.work.WorkStatus;
import dh13c4.minhduc.backend.work.WorkStatusRules;
import dh13c4.minhduc.backend.work.WorkStatusRules.State;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectService {

    private static final List<TaskStatus> OPEN_STATUSES =
            Arrays.stream(TaskStatus.values()).filter(TaskStatus::isOpen).toList();

    private final ProjectRepository projects;
    private final GoalRepository goals;
    private final TaskRepository tasks;
    private final ProgressService progress;
    private final Clock clock;

    public ProjectService(
            ProjectRepository projects,
            GoalRepository goals,
            TaskRepository tasks,
            ProgressService progress,
            Clock clock) {
        this.projects = projects;
        this.goals = goals;
        this.tasks = tasks;
        this.progress = progress;
        this.clock = clock;
    }

    /** goalId rong thi lay tat ca project; co goalId thi chi lay project cua Goal do. */
    @Transactional(readOnly = true)
    public List<ProjectResponse> list(Long goalId) {
        Sort byName = Sort.by("name");
        List<Project> found = goalId == null ? projects.findAll(byName) : projects.findByGoalId(goalId, byName);
        Map<Long, Integer> progressByProject = progress.byProject(found.stream().map(Project::getId).toList());
        return found.stream()
                .map(project -> ProjectResponse.from(project, progressByProject.get(project.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        WorkDates.requireOrdered(request.startDate(), request.dueDate());
        if (request.goalId() != null) {
            requireGoalAllowsOpenProject(requireGoal(request.goalId()));
        }
        Project project = new Project();
        copy(request, project);
        return toResponse(projects.saveAndFlush(project));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request) {
        WorkDates.requireOrdered(request.startDate(), request.dueDate());
        Project project = find(id);
        // Chi kiem tra khi doi sang Goal khac: sua noi dung trong Goal da dong van duoc (R7).
        if (request.goalId() != null && !Objects.equals(request.goalId(), project.getGoalId())) {
            Goal goal = requireGoal(request.goalId());
            if (project.getStatus() == WorkStatus.ACTIVE) {
                requireGoalAllowsOpenProject(goal);
            }
        }
        copy(request, project);
        return toResponse(projects.saveAndFlush(project));
    }

    /** Xoa Project: DB dat project_id cua cac task ve NULL (task ve Inbox). */
    @Transactional
    public void delete(Long id) {
        projects.delete(find(id));
    }

    /** ACTIVE sang COMPLETED; chi duoc khi khong con task mo (R8). */
    @Transactional
    public ProjectResponse complete(Long id) {
        Project project = find(id);
        State next = WorkStatusRules.complete(stateOf(project), Instant.now(clock));
        if (tasks.countByProjectIdAndStatusIn(id, OPEN_STATUSES) > 0) {
            throw new WorkTransitionException(ConflictCode.PROJECT_HAS_OPEN_TASKS, "Project con task dang mo");
        }
        return apply(project, next);
    }

    @Transactional
    public ProjectResponse archive(Long id) {
        Project project = find(id);
        return apply(project, WorkStatusRules.archive(stateOf(project)));
    }

    /** Khoi phuc tu ARCHIVED; neu ve ACTIVE thi Goal cua no phai dang mo (R7). */
    @Transactional
    public ProjectResponse restore(Long id) {
        Project project = find(id);
        State next = WorkStatusRules.restore(stateOf(project));
        requireGoalOpenIfActive(project, next);
        return apply(project, next);
    }

    /** Mo lai COMPLETED ve ACTIVE; Goal cua no phai dang mo (R7). */
    @Transactional
    public ProjectResponse reopen(Long id) {
        Project project = find(id);
        State next = WorkStatusRules.reopen(stateOf(project));
        requireGoalOpenIfActive(project, next);
        return apply(project, next);
    }

    private void requireGoalOpenIfActive(Project project, State next) {
        if (next.status() == WorkStatus.ACTIVE && project.getGoalId() != null) {
            requireGoalAllowsOpenProject(requireGoal(project.getGoalId()));
        }
    }

    /** R7: khong dua duoc Project dang mo vao Goal da dong (COMPLETED hoac ARCHIVED). */
    private static void requireGoalAllowsOpenProject(Goal goal) {
        if (goal.getStatus() != WorkStatus.ACTIVE) {
            throw new WorkTransitionException(ConflictCode.GOAL_CLOSED, "Goal da dong, hay khoi phuc Goal truoc");
        }
    }

    private Goal requireGoal(Long goalId) {
        return goals.findById(goalId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Goal khong ton tai"));
    }

    private ProjectResponse apply(Project project, State next) {
        project.setStatus(next.status());
        project.setCompletedAt(next.completedAt());
        return toResponse(projects.saveAndFlush(project));
    }

    private static State stateOf(Project project) {
        return new State(project.getStatus(), project.getCompletedAt());
    }

    private static void copy(ProjectRequest request, Project project) {
        project.setGoalId(request.goalId());
        project.setName(request.name().strip());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setDueDate(request.dueDate());
    }

    private ProjectResponse toResponse(Project project) {
        Map<Long, Integer> progressByProject = progress.byProject(List.of(project.getId()));
        return ProjectResponse.from(project, progressByProject.get(project.getId()));
    }

    private Project find(Long id) {
        return projects.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay project " + id));
    }
}
