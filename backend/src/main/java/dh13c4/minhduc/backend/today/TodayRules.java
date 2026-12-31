package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.ProgressCalculator;
import dh13c4.minhduc.backend.task.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Luat phan loai cua trang Hom nay (SRS T2 den T7) va han task tren Lich (T11), lop thuan: khong phu thuoc Spring hay DB. Day la NOI DUY NHAT
 * quyet dinh task nao hien o muc nao, de web, Telegram va tom tat dau ngay dung chung mot luat. Dinh nghia "la" lay
 * tu {@link ProgressCalculator}; ranh gioi ngay theo mui gio tai khoan qua {@link EventTimes}.
 */
public final class TodayRules {

    /** Muc "7 ngay toi": ngay cua han hieu luc tu today + 1 den today + NEXT_DAYS, bao gom (SRS T5). */
    public static final int NEXT_DAYS = 7;
    /** So "xong trong 7 ngay": tu 00:00 ngay today - (DONE_WINDOW_DAYS - 1) den now (SRS T7). */
    static final int DONE_WINDOW_DAYS = 7;

    /** Thu tu cac muc cung la thu tu xet (SRS T5). */
    public enum Section {
        /** Nam trong dong su kien hom nay (T6). */
        EVENT,
        OVERDUE,
        DUE_TODAY,
        NEXT_DAYS,
        IN_PROGRESS
    }

    /** Nguon cua han hieu luc (T4). */
    public enum DueSource {
        OWN,
        PARENT
    }

    /**
     * Du lieu toi thieu cua mot task. Phai co MOI task (ke ca da dong, ke ca subtask da huy) de xac dinh la.
     *
     * @param containerClosed Project hoac Goal chua task khong con ACTIVE (R7); task o Inbox thi false
     */
    public record TaskRow(
            Long id,
            Long parentTaskId,
            TaskStatus status,
            Priority priority,
            Instant dueAt,
            Instant completedAt,
            boolean containerClosed) {
    }

    /** Mot su kien hom nay, theo dung thu tu cua agenda (E6). taskId rong neu su kien khong gan task. */
    public record EventRow(Long eventId, Long taskId) {
    }

    /**
     * Vi tri cua mot task tren trang. effectiveDueAt va dueSource rong khi task khong co han. eventId chi co o muc
     * EVENT. overdue = han hieu luc da qua (o muc EVENT dung de gan nhan "Qua han").
     */
    public record Placement(
            Long taskId, Section section, Instant effectiveDueAt, DueSource dueSource, boolean overdue, Long eventId) {
    }

    public record Result(List<Placement> placements, long doneInWindow) {

        public List<Placement> in(Section section) {
            return placements.stream().filter(placement -> placement.section() == section).toList();
        }
    }

    /**
     * Mot task tren mot ngay cua Lich (SRS T11). eventId co khi task gan mot su kien cung ngay: task hien trong dong su
     * kien do (nhu T6), khong hien thanh dong han rieng.
     */
    public record DayDue(Long taskId, Instant effectiveDueAt, DueSource dueSource, boolean overdue, Long eventId) {
    }

    /**
     * Han hieu luc (T4). ownerTaskId la task cap han: chinh task (OWN) hoac task cha (PARENT); thong ke dung no de xet
     * lich su doi han (SRS S5). Ca ba rong khi task khong co han.
     */
    public record EffectiveDue(Instant at, DueSource source, Long ownerTaskId) {
        public static final EffectiveDue NONE = new EffectiveDue(null, null, null);
    }

    private TodayRules() {
    }

    /**
     * Phan loai task cho trang Hom nay. Moi task xuat hien toi da mot lan: truoc het trong dong su kien hom nay, roi
     * Qua han, Hom nay, 7 ngay toi, Dang lam (T5, T6).
     *
     * @param tasks moi task
     * @param todayEvents su kien hom nay theo thu tu agenda
     */
    public static Result classify(Collection<TaskRow> tasks, List<EventRow> todayEvents, Instant now, ZoneId zone) {
        LocalDate today = LocalDate.ofInstant(now, zone);
        Instant tomorrowStart = EventTimes.startOfDay(today.plusDays(1), zone);
        Instant nextDaysEnd = EventTimes.startOfDay(today.plusDays(NEXT_DAYS + 1), zone);
        Instant doneWindowStart = EventTimes.startOfDay(today.minusDays(DONE_WINDOW_DAYS - 1), zone);

        Map<Long, TaskRow> byId = tasks.stream().collect(Collectors.toMap(TaskRow::id, Function.identity()));
        Set<Long> nonLeaves =
                ProgressCalculator.parentsWithEligibleChildren(tasks, TaskRow::parentTaskId, TaskRow::status);

        List<Placement> placements = new ArrayList<>();
        Set<Long> placed = new HashSet<>();

        // T6: task gan su kien hom nay nam trong dong su kien dau tien gan no.
        for (EventRow event : todayEvents) {
            TaskRow task = event.taskId() == null ? null : byId.get(event.taskId());
            if (task == null || placed.contains(task.id()) || !shown(task, byId, nonLeaves)) {
                continue;
            }
            EffectiveDue due = effectiveDue(task, byId);
            boolean overdue = due.at() != null && due.at().isBefore(now);
            placements.add(new Placement(task.id(), Section.EVENT, due.at(), due.source(), overdue, event.eventId()));
            placed.add(task.id());
        }

        // T5: cac muc con lai.
        List<Placement> rest = new ArrayList<>();
        for (TaskRow task : tasks) {
            if (placed.contains(task.id()) || !shown(task, byId, nonLeaves)) {
                continue;
            }
            EffectiveDue due = effectiveDue(task, byId);
            Section section = section(task.status(), due.at(), now, tomorrowStart, nextDaysEnd);
            if (section != null) {
                rest.add(new Placement(
                        task.id(), section, due.at(), due.source(), section == Section.OVERDUE, null));
            }
        }
        rest.sort(Comparator
                .comparing((Placement placement) -> placement.section().ordinal())
                .thenComparing(Placement::effectiveDueAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(placement -> byId.get(placement.taskId()).priority().code())
                .thenComparing(Placement::taskId));
        placements.addAll(rest);

        // T7: chi dem la, de khong dem doi task cha.
        long done = tasks.stream()
                .filter(task -> task.status() == TaskStatus.DONE && !nonLeaves.contains(task.id()))
                .filter(task -> task.completedAt() != null
                        && !task.completedAt().isBefore(doneWindowStart)
                        && !task.completedAt().isAfter(now))
                .count();
        return new Result(List.copyOf(placements), done);
    }

    /**
     * Han task tren Lich (SRS T11): task duoc xet nhu T3, nam o ngay cua han hieu luc (T4) neu ngay do trong khoang
     * from..to. Task qua han chi o ngay han goc, khong lap lai vao hom nay. Task gan mot su kien cung ngay thi ghi
     * eventId cua su kien dau tien gan no trong ngay do (thu tu agenda). Trong ngay: han, roi uu tien, roi id. Chi tra
     * ve ngay co task.
     *
     * @param tasks moi task
     * @param eventsByDay su kien tung ngay theo thu tu agenda
     */
    public static Map<LocalDate, List<DayDue>> dueByDay(
            Collection<TaskRow> tasks,
            Map<LocalDate, List<EventRow>> eventsByDay,
            LocalDate from,
            LocalDate to,
            Instant now,
            ZoneId zone) {
        Map<Long, TaskRow> byId = tasks.stream().collect(Collectors.toMap(TaskRow::id, Function.identity()));
        Map<LocalDate, List<DayDue>> result = new TreeMap<>();
        openDues(tasks).forEach((taskId, due) -> {
            LocalDate date = LocalDate.ofInstant(due.at(), zone);
            if (date.isBefore(from) || date.isAfter(to)) {
                return;
            }
            Long eventId = eventsByDay.getOrDefault(date, List.of()).stream()
                    .filter(event -> taskId.equals(event.taskId()))
                    .map(EventRow::eventId)
                    .findFirst()
                    .orElse(null);
            result.computeIfAbsent(date, day -> new ArrayList<>())
                    .add(new DayDue(taskId, due.at(), due.source(), due.at().isBefore(now), eventId));
        });
        result.values().forEach(day -> day.sort(Comparator
                .comparing(DayDue::effectiveDueAt)
                .thenComparing(dayDue -> byId.get(dayDue.taskId()).priority().code())
                .thenComparing(DayDue::taskId)));
        return result;
    }

    /**
     * Han hieu luc (T4) cua moi task duoc xet (T3), theo id; task khong co han thi khong co trong ket qua. Dung cho cac
     * noi khong chia theo muc cua trang Hom nay: Lich (T11) va de xuat chu dong (P4).
     */
    public static Map<Long, EffectiveDue> openDues(Collection<TaskRow> tasks) {
        Map<Long, TaskRow> byId = tasks.stream().collect(Collectors.toMap(TaskRow::id, Function.identity()));
        Set<Long> nonLeaves =
                ProgressCalculator.parentsWithEligibleChildren(tasks, TaskRow::parentTaskId, TaskRow::status);
        Map<Long, EffectiveDue> dues = new LinkedHashMap<>();
        for (TaskRow task : tasks) {
            EffectiveDue due = effectiveDue(task, byId);
            if (due.at() != null && shown(task, byId, nonLeaves)) {
                dues.put(task.id(), due);
            }
        }
        return dues;
    }

    /**
     * T3: la dang mo, khong nam trong khoi da dong (Project hoac Goal khong ACTIVE, hoac task cha da huy).
     * Task bi chan van duoc xet: co chan chi de hien thi.
     */
    private static boolean shown(TaskRow task, Map<Long, TaskRow> byId, Set<Long> nonLeaves) {
        if (!task.status().isOpen() || nonLeaves.contains(task.id()) || task.containerClosed()) {
            return false;
        }
        TaskRow parent = task.parentTaskId() == null ? null : byId.get(task.parentTaskId());
        return parent == null || parent.status() != TaskStatus.CANCELLED;
    }

    private static EffectiveDue effectiveDue(TaskRow task, Map<Long, TaskRow> byId) {
        return effectiveDue(task, byId, TaskRow::id, TaskRow::parentTaskId, TaskRow::dueAt);
    }

    /**
     * T4, NOI DUY NHAT tinh han hieu luc: han cua chinh task; trong thi lay han cua task cha (subtask chi mot cap).
     * Dang tong quat de trang Hom nay, Lich va Thong ke dung chung voi kieu dong rieng cua tung noi.
     */
    public static <T> EffectiveDue effectiveDue(
            T task, Map<Long, T> byId, Function<T, Long> id, Function<T, Long> parentId, Function<T, Instant> dueAt) {
        if (dueAt.apply(task) != null) {
            return new EffectiveDue(dueAt.apply(task), DueSource.OWN, id.apply(task));
        }
        Long parentTaskId = parentId.apply(task);
        T parent = parentTaskId == null ? null : byId.get(parentTaskId);
        if (parent != null && dueAt.apply(parent) != null) {
            return new EffectiveDue(dueAt.apply(parent), DueSource.PARENT, parentTaskId);
        }
        return EffectiveDue.NONE;
    }

    /** T5 cho task khong nam trong dong su kien; null = khong hien. */
    private static Section section(
            TaskStatus status, Instant due, Instant now, Instant tomorrowStart, Instant nextDaysEnd) {
        if (due != null) {
            if (due.isBefore(now)) {
                return Section.OVERDUE;
            }
            if (due.isBefore(tomorrowStart)) {
                return Section.DUE_TODAY;
            }
            if (due.isBefore(nextDaysEnd)) {
                return Section.NEXT_DAYS;
            }
        }
        return status == TaskStatus.IN_PROGRESS ? Section.IN_PROGRESS : null;
    }
}
