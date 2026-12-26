package dh13c4.minhduc.backend.task;

import dh13c4.minhduc.backend.common.TextValues;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.reminder.ReminderService;
import dh13c4.minhduc.backend.tag.TagRepository;
import dh13c4.minhduc.backend.task.TaskStateRules.State;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkStatus;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * CRUD Task cung cac thao tac trang thai. Moi thay doi status, progress, completed_at, cancelled_at deu di qua
 * {@link TaskStateRules}; sau moi thay doi cua mot subtask, task cha duoc tinh lai (luat R4).
 */
@Service
public class TaskService {

    /** Uu tien cao truoc (1 la cao nhat), han gan truoc, task khong han o cuoi. */
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.asc("priority"), Sort.Order.asc("dueAt").nullsLast(), Sort.Order.asc("id"));

    private final TaskRepository tasks;
    private final TaskRescheduleHistoryRepository rescheduleHistory;
    private final ProjectRepository projects;
    private final GoalRepository goals;
    private final TagRepository tags;
    private final ReminderService reminders;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public TaskService(
            TaskRepository tasks,
            TaskRescheduleHistoryRepository rescheduleHistory,
            ProjectRepository projects,
            GoalRepository goals,
            TagRepository tags,
            ReminderService reminders,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.tasks = tasks;
        this.rescheduleHistory = rescheduleHistory;
        this.projects = projects;
        this.goals = goals;
        this.tags = tags;
        this.reminders = reminders;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    // ---- Doc ----

    /**
     * @param projectId chi lay task cua project nay
     * @param inbox true thi chi lay task Inbox (khong thuoc project nao)
     * @param parentTaskId chi lay subtask cua task nay
     * @param status chi lay task co trang thai nay
     */
    @Transactional(readOnly = true)
    public List<TaskResponse> list(Long projectId, boolean inbox, Long parentTaskId, TaskStatus status) {
        Specification<Task> spec = (root, query, cb) -> cb.conjunction();
        if (projectId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("projectId"), projectId));
        }
        if (inbox) {
            spec = spec.and((root, query, cb) -> cb.isNull(root.get("projectId")));
        }
        if (parentTaskId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("parentTaskId"), parentTaskId));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        return toResponses(tasks.findAll(spec, DEFAULT_SORT));
    }

    @Transactional(readOnly = true)
    public TaskResponse get(Long id) {
        return toResponse(find(id));
    }

    // ---- Tao, sua, xoa ----

    @Transactional
    public TaskResponse create(TaskCreateRequest request) {
        Task parent = request.parentTaskId() == null ? null : requireParent(request.parentTaskId());
        // Subtask luon cung project voi cha (R2).
        Long projectId = parent != null ? parent.getProjectId() : request.projectId();
        if (parent == null && projectId != null) {
            requireProject(projectId);
        }
        // Task moi la viec mo, nen khong duoc dat vao khoi da dong (R7).
        requireOpenBlock(projectId, parent);

        // Chan lan nhau (lat C): task chan phai ton tai; subtask khong bi chan boi chinh cha cua no.
        Long blockerId = request.blockedByTaskId();
        if (blockerId != null) {
            requireBlocker(blockerId);
            if (parent != null && blockerId.equals(parent.getId())) {
                throw new WorkTransitionException(
                        ConflictCode.PARENT_CHILD_BLOCK, "Subtask khong bi chan boi cha cua no (cha von da cho cac con)");
            }
        }

        Task task = new Task();
        task.setProjectId(projectId);
        task.setParentTaskId(parent == null ? null : parent.getId());
        task.setBlockedByTaskId(blockerId);
        task.setTitle(request.title().strip());
        task.setDescription(request.description());
        task.setReminderNote(TextValues.blankToNull(request.reminderNote()));
        task.setPriority(request.priority() == null ? Priority.MEDIUM : request.priority());
        task.setEstimatedMinutes(request.estimatedMinutes());
        task.setActualMinutes(request.actualMinutes());
        task.setDueAt(request.dueAt());
        task.getTagIds().addAll(resolveTags(request.tagIds()));

        Task saved = tasks.saveAndFlush(task);
        reminders.syncAutoReminder(saved.getId(), saved.getDueAt());
        // Them subtask mo vao cha da DONE thi cha tu mo lai (R4).
        recomputeParent(saved.getParentTaskId());
        return toResponse(saved);
    }

    @Transactional
    public TaskResponse update(Long id, TaskUpdateRequest request) {
        Task task = find(id);
        Long oldParentId = task.getParentTaskId();
        boolean open = task.getStatus().isOpen();
        boolean parentChanges = !Objects.equals(request.parentTaskId(), oldParentId);

        Task newParent = null;
        if (request.parentTaskId() != null) {
            newParent = parentChanges ? requireParent(request.parentTaskId()) : find(oldParentId);
        }
        if (parentChanges && newParent != null) {
            if (newParent.getId().equals(task.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Task khong the la cha cua chinh no");
            }
            // Task da co dong con (ke ca con da huy) thi khong thanh subtask duoc (R2).
            if (tasks.existsByParentTaskId(task.getId())) {
                throw new WorkTransitionException(
                        ConflictCode.HAS_SUBTASKS, "Task da co subtask nen khong the thanh subtask");
            }
            if (open && newParent.getStatus() == TaskStatus.CANCELLED) {
                throw new WorkTransitionException(
                        ConflictCode.PARENT_CANCELLED, "Task cha da huy, hay mo lai task cha truoc");
            }
        }

        // Subtask theo project cua cha; go cha hoac task thuong thi theo projectId trong request.
        Long targetProject = newParent != null ? newParent.getProjectId() : request.projectId();
        if (newParent == null && targetProject != null && !Objects.equals(targetProject, task.getProjectId())) {
            requireProject(targetProject);
        }
        boolean projectChanges = !Objects.equals(targetProject, task.getProjectId());
        // Dua viec dang mo vao khoi da dong thi khong duoc (R7).
        if (projectChanges && open) {
            requireOpenBlock(targetProject, null);
        }

        // Chan lan nhau (lat C): kiem tra HET truoc khi sua gi, de loi thi khong de lai trang thai do dang.
        Long blockerId = request.blockedByTaskId();
        if (blockerId != null) {
            if (blockerId.equals(task.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Task khong the bi chan boi chinh no");
            }
            requireBlocker(blockerId);
            if (!Objects.equals(blockerId, task.getBlockedByTaskId())) {
                BlockingRules.requireCanBlock(graph(), task.getId(), blockerId);
            }
            if (newParent != null && blockerId.equals(newParent.getId())) {
                throw new WorkTransitionException(
                        ConflictCode.PARENT_CHILD_BLOCK, "Subtask khong bi chan boi cha cua no (cha von da cho cac con)");
            }
        }
        if (parentChanges && newParent != null) {
            BlockingRules.requireCanBeSubtask(graph(), task.getId(), newParent.getId(), blockerId);
        }

        Set<Long> newTags = resolveTags(request.tagIds());

        task.setParentTaskId(newParent == null ? null : newParent.getId());
        task.setBlockedByTaskId(blockerId);
        task.setProjectId(targetProject);
        task.setTitle(request.title().strip());
        task.setDescription(request.description());
        task.setReminderNote(TextValues.blankToNull(request.reminderNote()));
        task.setPriority(request.priority());
        task.setEstimatedMinutes(request.estimatedMinutes());
        task.setActualMinutes(request.actualMinutes());
        task.getTagIds().clear();
        task.getTagIds().addAll(newTags);
        if (projectChanges) {
            // Doi project cua cha thi doi theo cac subtask (R2).
            for (Task child : tasks.findByParentTaskId(task.getId())) {
                child.setProjectId(targetProject);
            }
        }
        tasks.saveAndFlush(task);

        if (parentChanges) {
            // Doi hoac go cha thi tinh lai ca cha cu lan cha moi (R2).
            recomputeParent(oldParentId);
            recomputeParent(task.getParentTaskId());
        }
        return toResponse(task);
    }

    /** Xoa vinh vien: DB xoa luon subtask, tag, nhac viec, lich su doi han; sau do tinh lai cha cu (R2). */
    @Transactional
    public void delete(Long id) {
        Task task = find(id);
        Long parentId = task.getParentTaskId();
        tasks.delete(task);
        tasks.flush();
        recomputeParent(parentId);
    }

    // ---- Trang thai (luat R3, R4) ----

    @Transactional
    public TaskResponse setProgress(Long id, int progress) {
        Task task = find(id);
        requireLeaf(task);
        return applyState(task, TaskStateRules.setProgress(stateOf(task), progress, Instant.now(clock)));
    }

    @Transactional
    public TaskResponse setStatus(Long id, SettableStatus status) {
        Task task = find(id);
        requireLeaf(task);
        return applyState(task, TaskStateRules.setStatus(stateOf(task), status, Instant.now(clock)));
    }

    /**
     * Mo lai task DONE hoac CANCELLED. Task la ve TODO, 0. Task cha CANCELLED thi tinh lai tu cac con
     * (co the ra DONE neu cac con con lai deu DONE); task cha DONE do con quyet dinh nen khong mo lai tay duoc.
     */
    @Transactional
    public TaskResponse reopen(Long id) {
        Task task = find(id);
        if (!hasEligibleChildren(task)) {
            return applyState(task, TaskStateRules.reopen(stateOf(task)));
        }
        if (task.getStatus() != TaskStatus.CANCELLED) {
            throw new WorkTransitionException(
                    ConflictCode.PARENT_DERIVED, "Task cha tu cap nhat theo subtask, hay mo lai subtask");
        }
        State derived = deriveFromChildren(task);
        if (derived.status().isOpen()) {
            requireOpenBlock(task.getProjectId(), null);
        }
        assign(task, derived);
        tasks.saveAndFlush(task);
        return toResponse(task);
    }

    // ---- Huy va doi han (B2) ----

    /**
     * Huy mot task dang mo (R3, R6). Task cha: huy luon cac con dang mo voi cung mot moc cancelled_at; con DONE
     * giu nguyen va van duoc tinh. Task DONE tra 409 (phai mo lai truoc). Huy mot subtask thi tinh lai cha.
     * Huy la dong viec nen duoc phep ca trong khoi da dong (R7 chi chan viec mo them vao khoi dong).
     */
    @Transactional
    public TaskResponse cancel(Long id) {
        Task task = find(id);
        Instant now = Instant.now(clock);
        State next = TaskStateRules.cancel(stateOf(task), now);

        if (hasEligibleChildren(task)) {
            for (Task child : tasks.findByParentTaskIdAndStatusNot(task.getId(), TaskStatus.CANCELLED)) {
                if (child.getStatus().isOpen()) {
                    assign(child, TaskStateRules.cancel(stateOf(child), now));
                }
            }
        }
        assign(task, next);
        tasks.saveAndFlush(task);
        recomputeParent(task.getParentTaskId());
        return toResponse(task);
    }

    /**
     * Doi han (duong DUY NHAT doi due_at sau luc tao, R10): ghi mot dong lich su cung transaction. Han moi rong
     * la bo han. Han khong doi thi khong ghi gi (V4 cam dong khong doi). Cung transaction, cac nhac PENDING cua task
     * doi theo so ngay chenh lech va giu gio trong ngay, nhac tu dong truoc han tinh lai theo han moi (R12).
     */
    @Transactional
    public TaskResponse reschedule(Long id, Instant requestedDueAt, String reason) {
        Task task = find(id);
        // PostgreSQL luu toi micro giay: cat de so sanh khop gia tri se doc lai tu DB.
        Instant newDueAt = requestedDueAt == null ? null : requestedDueAt.truncatedTo(ChronoUnit.MICROS);
        Instant oldDueAt = task.getDueAt();
        if (Objects.equals(oldDueAt, newDueAt)) {
            return toResponse(task);
        }

        task.setDueAt(newDueAt);
        tasks.saveAndFlush(task);

        TaskRescheduleHistory row = new TaskRescheduleHistory();
        row.setTaskId(task.getId());
        row.setOldDueAt(oldDueAt);
        row.setNewDueAt(newDueAt);
        row.setReason(reason == null || reason.isBlank() ? null : reason.strip());
        row.setSource(RescheduleSource.USER);
        rescheduleHistory.saveAndFlush(row);
        reminders.shiftForTaskDue(task.getId(), oldDueAt, newDueAt, accountTimeZone.current());
        return toResponse(task);
    }

    /** Lich su doi han cua task, moi nhat truoc. */
    @Transactional(readOnly = true)
    public List<RescheduleResponse> listReschedules(Long id) {
        Task task = find(id);
        return rescheduleHistory.findByTaskIdOrderByCreatedAtDescIdDesc(task.getId()).stream()
                .map(RescheduleResponse::from)
                .toList();
    }

    // ---- Ham phu ----

    private TaskResponse applyState(Task task, State next) {
        boolean reopening = !task.getStatus().isOpen() && next.status().isOpen();
        if (reopening) {
            // Lam mot viec da dong thanh viec mo trong khoi da dong thi khong duoc (R7).
            Task parent = task.getParentTaskId() == null ? null : find(task.getParentTaskId());
            requireOpenBlock(task.getProjectId(), parent);
        }
        assign(task, next);
        tasks.saveAndFlush(task);
        recomputeParent(task.getParentTaskId());
        return toResponse(task);
    }

    /** Tinh lai task cha tu cac con du dieu kien (R4); cha da CANCELLED thi khong doi, khong con du dieu kien thi la (R5). */
    private void recomputeParent(Long parentId) {
        if (parentId == null) {
            return;
        }
        Task parent = tasks.findById(parentId).orElse(null);
        if (parent == null || parent.getStatus() == TaskStatus.CANCELLED || !hasEligibleChildren(parent)) {
            return;
        }
        assign(parent, deriveFromChildren(parent));
        tasks.saveAndFlush(parent);
    }

    private State deriveFromChildren(Task parent) {
        List<Task> eligible = tasks.findByParentTaskIdAndStatusNot(parent.getId(), TaskStatus.CANCELLED);
        List<TaskProgressRow> rows = eligible.stream()
                .map(child -> new TaskProgressRow(
                        child.getId(), child.getProjectId(), child.getParentTaskId(), child.getStatus(),
                        child.getProgress()))
                .toList();
        Instant latestCompletedAt = eligible.stream()
                .map(Task::getCompletedAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(Instant.now(clock));
        return TaskStateRules.deriveParent(rows, latestCompletedAt);
    }

    private static void assign(Task task, State state) {
        task.setStatus(state.status());
        task.setProgress(state.progress());
        task.setCompletedAt(state.completedAt());
        task.setCancelledAt(state.cancelledAt());
    }

    private static State stateOf(Task task) {
        return new State(task.getStatus(), task.getProgress(), task.getCompletedAt(), task.getCancelledAt());
    }

    private boolean hasEligibleChildren(Task task) {
        return tasks.countByParentTaskIdAndStatusNot(task.getId(), TaskStatus.CANCELLED) > 0;
    }

    /** Task co subtask du dieu kien thi status va progress do con quyet dinh, khong dat tay duoc (R4). */
    private void requireLeaf(Task task) {
        if (hasEligibleChildren(task)) {
            throw new WorkTransitionException(
                    ConflictCode.PARENT_DERIVED, "Task cha tu cap nhat theo subtask, khong dat tay duoc");
        }
    }

    /** Cha phai ton tai (400) va phai la task thuong, khong phai subtask (R2, 409). */
    private Task requireParent(Long parentId) {
        Task parent = tasks.findById(parentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Task cha khong ton tai"));
        if (parent.getParentTaskId() != null) {
            throw new WorkTransitionException(
                    ConflictCode.SUBTASK_DEPTH, "Subtask khong the co subtask (chi mot cap)");
        }
        return parent;
    }

    private Project requireProject(Long projectId) {
        return projects.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project khong ton tai"));
    }

    /**
     * R7: khong dua viec dang mo vao khoi da dong. Khoi dong = task cha CANCELLED, Project COMPLETED hoac
     * ARCHIVED, Goal cua Project COMPLETED hoac ARCHIVED. Task cha DONE khong tinh la khoi dong: no tu mo lai.
     */
    private void requireOpenBlock(Long projectId, Task parent) {
        if (parent != null && parent.getStatus() == TaskStatus.CANCELLED) {
            throw new WorkTransitionException(
                    ConflictCode.PARENT_CANCELLED, "Task cha da huy, hay mo lai task cha truoc");
        }
        if (projectId == null) {
            return;
        }
        Project project = requireProject(projectId);
        if (project.getStatus() != WorkStatus.ACTIVE) {
            throw new WorkTransitionException(
                    ConflictCode.PROJECT_CLOSED, "Project da dong, hay khoi phuc Project truoc");
        }
        if (project.getGoalId() != null) {
            goals.findById(project.getGoalId()).ifPresent(goal -> {
                if (goal.getStatus() != WorkStatus.ACTIVE) {
                    throw new WorkTransitionException(
                            ConflictCode.GOAL_CLOSED, "Goal da dong, hay khoi phuc Goal truoc");
                }
            });
        }
    }

    /** Moi id tag phai ton tai (400); tra ve tap rong neu khong gan tag nao. */
    private Set<Long> resolveTags(Set<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        if (tags.countByIdIn(tagIds) != tagIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Co tag khong ton tai");
        }
        return new LinkedHashSet<>(tagIds);
    }

    /** Task chan phai ton tai (400); duoc phep o Project khac hoac Inbox. */
    private Task requireBlocker(Long blockerId) {
        return tasks.findById(blockerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Task chan khong ton tai"));
    }

    /** Doc cau truc chan va cha-con tu DB cho {@link BlockingRules}. */
    private BlockingRules.Graph graph() {
        return new BlockingRules.Graph() {
            @Override
            public Long blockedBy(Long taskId) {
                return tasks.findById(taskId).map(Task::getBlockedByTaskId).orElse(null);
            }

            @Override
            public Long parent(Long taskId) {
                return tasks.findById(taskId).map(Task::getParentTaskId).orElse(null);
            }

            @Override
            public List<Long> children(Long taskId) {
                return tasks.findByParentTaskId(taskId).stream().map(Task::getId).toList();
            }
        };
    }

    private TaskResponse toResponse(Task task) {
        Task blocker = task.getBlockedByTaskId() == null
                ? null
                : tasks.findById(task.getBlockedByTaskId()).orElse(null);
        return TaskResponse.from(task, hasEligibleChildren(task), blocker, accountTimeZone.current());
    }

    /**
     * Phan hoi cua nhieu task, cung thu tu; lay so con du dieu kien va task chan cua ca danh sach trong vai truy van.
     * Trang Hom nay dung lai de task tren do giong het task o trang Task.
     */
    @Transactional(readOnly = true)
    public List<TaskResponse> toResponses(List<Task> found) {
        if (found.isEmpty()) {
            return List.of();
        }
        List<Long> ids = found.stream().map(Task::getId).toList();
        Map<Long, Long> eligibleChildren = tasks.countChildrenExcluding(ids, TaskStatus.CANCELLED).stream()
                .collect(Collectors.toMap(ChildCount::parentId, ChildCount::count));
        // Lay task chan cua ca danh sach trong mot truy van.
        Set<Long> blockerIds = found.stream()
                .map(Task::getBlockedByTaskId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        ZoneId zone = accountTimeZone.current();
        Map<Long, Task> blockers = blockerIds.isEmpty()
                ? Map.of()
                : tasks.findAllById(blockerIds).stream()
                        .collect(Collectors.toMap(Task::getId, Function.identity()));
        return found.stream()
                .map(task -> TaskResponse.from(
                        task,
                        eligibleChildren.getOrDefault(task.getId(), 0L) > 0,
                        task.getBlockedByTaskId() == null ? null : blockers.get(task.getBlockedByTaskId()),
                        zone))
                .toList();
    }

    private Task find(Long id) {
        return tasks.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay task " + id));
    }
}
