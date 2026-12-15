package dh13c4.minhduc.backend.goal;

import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.task.ProgressService;
import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkDates;
import dh13c4.minhduc.backend.work.WorkStatus;
import dh13c4.minhduc.backend.work.WorkStatusRules;
import dh13c4.minhduc.backend.work.WorkStatusRules.State;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GoalService {

    private final GoalRepository goals;
    private final ProjectRepository projects;
    private final ProgressService progress;
    private final Clock clock;

    public GoalService(GoalRepository goals, ProjectRepository projects, ProgressService progress, Clock clock) {
        this.goals = goals;
        this.projects = projects;
        this.progress = progress;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list() {
        List<Goal> all = goals.findAll(Sort.by("name"));
        Map<Long, Integer> progressByGoal = progressOf(all.stream().map(Goal::getId).toList());
        return all.stream()
                .map(goal -> GoalResponse.from(goal, progressByGoal.get(goal.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public GoalResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public GoalResponse create(GoalRequest request) {
        WorkDates.requireOrdered(request.startDate(), request.dueDate());
        Goal goal = new Goal();
        copy(request, goal);
        return toResponse(goals.saveAndFlush(goal));
    }

    @Transactional
    public GoalResponse update(Long id, GoalRequest request) {
        WorkDates.requireOrdered(request.startDate(), request.dueDate());
        Goal goal = find(id);
        copy(request, goal);
        return toResponse(goals.saveAndFlush(goal));
    }

    /** Xoa Goal: DB dat goal_id cua cac Project ve NULL (Project giu lai). */
    @Transactional
    public void delete(Long id) {
        goals.delete(find(id));
    }

    /** ACTIVE sang COMPLETED; chi duoc khi khong con Project ACTIVE (R8). */
    @Transactional
    public GoalResponse complete(Long id) {
        Goal goal = find(id);
        State next = WorkStatusRules.complete(stateOf(goal), Instant.now(clock));
        if (projects.countByGoalIdAndStatus(id, WorkStatus.ACTIVE) > 0) {
            throw new WorkTransitionException(ConflictCode.GOAL_HAS_ACTIVE_PROJECTS, "Goal con Project ACTIVE");
        }
        return apply(goal, next);
    }

    @Transactional
    public GoalResponse archive(Long id) {
        Goal goal = find(id);
        return apply(goal, WorkStatusRules.archive(stateOf(goal)));
    }

    @Transactional
    public GoalResponse restore(Long id) {
        Goal goal = find(id);
        return apply(goal, WorkStatusRules.restore(stateOf(goal)));
    }

    @Transactional
    public GoalResponse reopen(Long id) {
        Goal goal = find(id);
        return apply(goal, WorkStatusRules.reopen(stateOf(goal)));
    }

    private GoalResponse apply(Goal goal, State next) {
        goal.setStatus(next.status());
        goal.setCompletedAt(next.completedAt());
        return toResponse(goals.saveAndFlush(goal));
    }

    private static State stateOf(Goal goal) {
        return new State(goal.getStatus(), goal.getCompletedAt());
    }

    private static void copy(GoalRequest request, Goal goal) {
        goal.setName(request.name().strip());
        goal.setDescription(request.description());
        goal.setStartDate(request.startDate());
        goal.setDueDate(request.dueDate());
    }

    private GoalResponse toResponse(Goal goal) {
        return GoalResponse.from(goal, progressOf(List.of(goal.getId())).get(goal.getId()));
    }

    /** goalId sang tien do; khong co khoa nghia la chua co tien do. */
    private Map<Long, Integer> progressOf(Collection<Long> goalIds) {
        if (goalIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> goalOfProject = projects.findByGoalIdIn(goalIds).stream()
                .collect(Collectors.toMap(Project::getId, Project::getGoalId));
        return progress.byGroup(goalOfProject);
    }

    private Goal find(Long id) {
        return goals.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay goal " + id));
    }
}
