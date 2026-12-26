package dh13c4.minhduc.backend.dashboard;

import dh13c4.minhduc.backend.task.ProgressCalculator;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayRules;
import dh13c4.minhduc.backend.today.TodayRules.EffectiveDue;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Luat thong ke (SRS S2 den S10), lop thuan: khong phu thuoc Spring hay DB. Day la NOI DUY NHAT tinh cac so do, de web,
 * Telegram va AI sau nay dung chung. Dinh nghia "la" lay tu {@link ProgressCalculator}, han hieu luc tu
 * {@link TodayRules#effectiveDue}; ngay theo mui gio tai khoan.
 */
public final class DashboardRules {

    /** Phan tram chi co khi mau so tu chung nay (S10). */
    public static final int MIN_SAMPLE = 10;
    /** So task bi doi nhieu nhat hien o khoi 3 (S9). */
    static final int TOP_POSTPONED = 5;

    /**
     * Du lieu toi thieu cua mot task. Phai co MOI task (ke ca da dong, subtask da huy) de xac dinh la.
     *
     * @param containerClosed Project hoac Goal chua task khong con ACTIVE (R7); Inbox thi false
     */
    public record TaskRow(
            Long id,
            Long parentTaskId,
            Long projectId,
            TaskStatus status,
            Instant dueAt,
            Instant createdAt,
            Instant completedAt,
            Instant cancelledAt,
            boolean containerClosed) {
    }

    /** Mot dong task_reschedule_history. */
    public record RescheduleRow(Long taskId, Instant oldDueAt, Instant newDueAt, Instant createdAt) {
    }

    public record Day(LocalDate date, int done, int created) {
    }

    /** Khoi 1 (S6). net = created - done - cancelled. */
    public record Flow(
            List<Day> days, int created, int done, int cancelled, int net, int openNow, int openInClosedBlocks) {
    }

    /** Khoi 2 (S7): moi task co han trong ky nam o dung mot nhom. */
    public record Outcomes(
            int onTimeNotPostponed,
            int onTimePostponed,
            int late,
            int overdueOpen,
            int cancelledAfterDue,
            int cancelledBeforeDue,
            int notYetDue) {

        static final Outcomes EMPTY = new Outcomes(0, 0, 0, 0, 0, 0, 0);

        /** Mau so: dung han (ca hai) + tre + con mo qua han + huy sau han. */
        public int denominator() {
            return onTimeNotPostponed + onTimePostponed + late + overdueOpen + cancelledAfterDue;
        }

        public int total() {
            return denominator() + cancelledBeforeDue + notYetDue;
        }

        public Integer onTimeRate() {
            return percent(onTimeNotPostponed + onTimePostponed, denominator());
        }

        public Integer strictOnTimeRate() {
            return percent(onTimeNotPostponed, denominator());
        }

        Outcomes plus(Outcome outcome) {
            return new Outcomes(
                    onTimeNotPostponed + (outcome == Outcome.ON_TIME_NOT_POSTPONED ? 1 : 0),
                    onTimePostponed + (outcome == Outcome.ON_TIME_POSTPONED ? 1 : 0),
                    late + (outcome == Outcome.LATE ? 1 : 0),
                    overdueOpen + (outcome == Outcome.OVERDUE_OPEN ? 1 : 0),
                    cancelledAfterDue + (outcome == Outcome.CANCELLED_AFTER_DUE ? 1 : 0),
                    cancelledBeforeDue + (outcome == Outcome.CANCELLED_BEFORE_DUE ? 1 : 0),
                    notYetDue + (outcome == Outcome.NOT_YET_DUE ? 1 : 0));
        }
    }

    /** Nhom cua mot task trong khoi 2 (S7). */
    public enum Outcome {
        ON_TIME_NOT_POSTPONED,
        ON_TIME_POSTPONED,
        LATE,
        OVERDUE_OPEN,
        CANCELLED_AFTER_DUE,
        CANCELLED_BEFORE_DUE,
        NOT_YET_DUE
    }

    /** Mot dong cua bang theo Project (S8); projectId rong la Inbox. */
    public record ProjectOutcomes(Long projectId, Outcomes outcomes) {
    }

    public record PostponedTask(Long taskId, int count) {
    }

    /** Khoi 3 (S9). */
    public record Postponements(int count, int tasks, List<PostponedTask> top) {
    }

    public record Result(Flow flow, Outcomes outcomes, List<ProjectOutcomes> projects, Postponements postponements) {
    }

    private DashboardRules() {
    }

    /**
     * Tinh ba khoi cho khoang from..to (bao gom, theo mui gio tai khoan).
     *
     * @param tasks moi task
     * @param reschedules moi dong lich su doi han
     * @param projectNames ten Project theo id, de xep bang theo Project (S8)
     */
    public static Result compute(
            Collection<TaskRow> tasks,
            Collection<RescheduleRow> reschedules,
            Map<Long, String> projectNames,
            LocalDate from,
            LocalDate to,
            Instant now,
            ZoneId zone) {
        Map<Long, TaskRow> byId = tasks.stream().collect(Collectors.toMap(TaskRow::id, Function.identity()));
        List<TaskRow> counted = counted(tasks);
        Set<Long> everPostponed = reschedules.stream()
                .filter(row -> isPostponement(row, zone))
                .map(RescheduleRow::taskId)
                .collect(Collectors.toSet());

        Flow flow = flow(counted, byId, from, to, zone);

        Outcomes overall = Outcomes.EMPTY;
        Map<Long, Outcomes> byProject = new HashMap<>();
        for (TaskRow task : counted) {
            EffectiveDue due = TodayRules.effectiveDue(
                    task, byId, TaskRow::id, TaskRow::parentTaskId, TaskRow::dueAt);
            if (due.at() == null || !within(due.at(), from, to, zone)) {
                continue;
            }
            Outcome outcome = outcome(task, due.at(), everPostponed.contains(due.ownerTaskId()), now);
            overall = overall.plus(outcome);
            byProject.merge(task.projectId(), Outcomes.EMPTY.plus(outcome), DashboardRules::sum);
        }

        return new Result(flow, overall, projectRows(byProject, projectNames), postponements(reschedules, from, to, zone));
    }

    /**
     * S5: mot lan doi = co ca han cu va han moi, va NGAY cua han moi (theo mui gio tai khoan) muon hon ngay cua han cu.
     * Sua gio trong cung ngay, keo han som len, dat han lan dau, bo han: khong phai doi.
     */
    public static boolean isPostponement(RescheduleRow row, ZoneId zone) {
        return row.oldDueAt() != null
                && row.newDueAt() != null
                && LocalDate.ofInstant(row.newDueAt(), zone).isAfter(LocalDate.ofInstant(row.oldDueAt(), zone));
    }

    /**
     * S4: task la tai thoi diem truy van, tru task CANCELLED co subtask (Huy task cha keo theo cac con, R6; task cha thanh
     * la theo R5 nhung chi cac con moi duoc tinh, de mot ke hoach 5 buoi khong bi dem 6 lan huy).
     */
    static List<TaskRow> counted(Collection<TaskRow> tasks) {
        Set<Long> nonLeaves =
                ProgressCalculator.parentsWithEligibleChildren(tasks, TaskRow::parentTaskId, TaskRow::status);
        Set<Long> hasChildren = tasks.stream()
                .map(TaskRow::parentTaskId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return tasks.stream()
                .filter(task -> !nonLeaves.contains(task.id()))
                .filter(task -> !(task.status() == TaskStatus.CANCELLED && hasChildren.contains(task.id())))
                .toList();
    }

    /** S7: xong dung han, so theo phut (S3). */
    public static boolean onTime(Instant completedAt, Instant due) {
        return !minute(completedAt).isAfter(minute(due));
    }

    /** S7, voi so sanh theo phut (S3). */
    static Outcome outcome(TaskRow task, Instant due, boolean postponed, Instant now) {
        return switch (task.status()) {
            case DONE -> onTime(task.completedAt(), due)
                    ? (postponed ? Outcome.ON_TIME_POSTPONED : Outcome.ON_TIME_NOT_POSTPONED)
                    : Outcome.LATE;
            case CANCELLED -> minute(task.cancelledAt()).isAfter(minute(due))
                    ? Outcome.CANCELLED_AFTER_DUE
                    : Outcome.CANCELLED_BEFORE_DUE;
            case TODO, IN_PROGRESS -> due.isBefore(now) ? Outcome.OVERDUE_OPEN : Outcome.NOT_YET_DUE;
        };
    }

    private static Flow flow(
            List<TaskRow> counted, Map<Long, TaskRow> byId, LocalDate from, LocalDate to, ZoneId zone) {
        Map<LocalDate, int[]> perDay = new LinkedHashMap<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            perDay.put(date, new int[2]);
        }
        int cancelled = 0;
        int openNow = 0;
        int openInClosed = 0;
        for (TaskRow task : counted) {
            if (task.status() == TaskStatus.DONE && task.completedAt() != null) {
                int[] day = perDay.get(LocalDate.ofInstant(task.completedAt(), zone));
                if (day != null) {
                    day[0]++;
                }
            }
            if (task.createdAt() != null) {
                int[] day = perDay.get(LocalDate.ofInstant(task.createdAt(), zone));
                if (day != null) {
                    day[1]++;
                }
            }
            if (task.status() == TaskStatus.CANCELLED && task.cancelledAt() != null
                    && within(task.cancelledAt(), from, to, zone)) {
                cancelled++;
            }
            if (task.status().isOpen()) {
                openNow++;
                if (inClosedBlock(task, byId)) {
                    openInClosed++;
                }
            }
        }
        List<Day> days = new ArrayList<>();
        int done = 0;
        int created = 0;
        for (Map.Entry<LocalDate, int[]> entry : perDay.entrySet()) {
            days.add(new Day(entry.getKey(), entry.getValue()[0], entry.getValue()[1]));
            done += entry.getValue()[0];
            created += entry.getValue()[1];
        }
        return new Flow(List.copyOf(days), created, done, cancelled, created - done - cancelled, openNow, openInClosed);
    }

    /** R7: Project hoac Goal khong ACTIVE, hoac task cha da huy (cung luat T3). */
    private static boolean inClosedBlock(TaskRow task, Map<Long, TaskRow> byId) {
        if (task.containerClosed()) {
            return true;
        }
        TaskRow parent = task.parentTaskId() == null ? null : byId.get(task.parentTaskId());
        return parent != null && parent.status() == TaskStatus.CANCELLED;
    }

    /** S8: xep theo mau so giam dan, roi ten Project; Inbox xep sau Project cung mau so. */
    private static List<ProjectOutcomes> projectRows(Map<Long, Outcomes> byProject, Map<Long, String> projectNames) {
        return byProject.entrySet().stream()
                .map(entry -> new ProjectOutcomes(entry.getKey(), entry.getValue()))
                .sorted(Comparator
                        .comparing((ProjectOutcomes row) -> row.outcomes().denominator(), Comparator.reverseOrder())
                        .thenComparing(row -> row.projectId() == null)
                        .thenComparing(row -> row.projectId() == null
                                ? ""
                                : projectNames.getOrDefault(row.projectId(), ""), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(row -> row.projectId() == null ? 0L : row.projectId()))
                .toList();
    }

    /** S9: cac lan doi co created_at trong ky, cua moi task (ke ca task cha). */
    private static Postponements postponements(
            Collection<RescheduleRow> reschedules, LocalDate from, LocalDate to, ZoneId zone) {
        Map<Long, Integer> perTask = new HashMap<>();
        int count = 0;
        for (RescheduleRow row : reschedules) {
            if (row.createdAt() != null && within(row.createdAt(), from, to, zone) && isPostponement(row, zone)) {
                perTask.merge(row.taskId(), 1, Integer::sum);
                count++;
            }
        }
        List<PostponedTask> top = perTask.entrySet().stream()
                .map(entry -> new PostponedTask(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(PostponedTask::count, Comparator.reverseOrder())
                        .thenComparing(PostponedTask::taskId))
                .limit(TOP_POSTPONED)
                .toList();
        return new Postponements(count, perTask.size(), top);
    }

    private static Outcomes sum(Outcomes a, Outcomes b) {
        return new Outcomes(
                a.onTimeNotPostponed() + b.onTimeNotPostponed(),
                a.onTimePostponed() + b.onTimePostponed(),
                a.late() + b.late(),
                a.overdueOpen() + b.overdueOpen(),
                a.cancelledAfterDue() + b.cancelledAfterDue(),
                a.cancelledBeforeDue() + b.cancelledBeforeDue(),
                a.notYetDue() + b.notYetDue());
    }

    /** Phan tram lam tron nua len; mau so duoi {@link #MIN_SAMPLE} thi rong ("chua du du lieu", S10). */
    static Integer percent(int numerator, int denominator) {
        if (denominator < MIN_SAMPLE) {
            return null;
        }
        return (int) ((200L * numerator + denominator) / (2L * denominator));
    }

    private static boolean within(Instant instant, LocalDate from, LocalDate to, ZoneId zone) {
        LocalDate date = LocalDate.ofInstant(instant, zone);
        return !date.isBefore(from) && !date.isAfter(to);
    }

    private static Instant minute(Instant instant) {
        return instant.truncatedTo(ChronoUnit.MINUTES);
    }

    /** Dung o test: tap id task duoc tinh. */
    static Set<Long> countedIds(Collection<TaskRow> tasks) {
        return counted(tasks).stream().map(TaskRow::id).collect(Collectors.toCollection(HashSet::new));
    }
}
