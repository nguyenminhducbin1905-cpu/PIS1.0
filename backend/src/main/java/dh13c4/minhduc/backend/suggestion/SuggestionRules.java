package dh13c4.minhduc.backend.suggestion;

import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.today.WorkText;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Bon luat phat hien, cau de xuat, thu tu chon va thoi gian nghi (SRS P4 den P6), lop thuan: khong phu thuoc Spring hay
 * DB. Moi ngay gio deu theo mui gio tai khoan. Viec nao duoc xet va han nao duoc tinh la luat cua trang Hom nay (T3,
 * T4), mot lan doi han la luat cua Thong ke (S5): {@link SuggestionScan} ap san roi dua vao day.
 */
final class SuggestionRules {

    /** Tran moi sang (P5). */
    static final int PER_MORNING = 3;
    /** Xet lich va han tu hom nay den hom nay + tung nay ngay (P4). */
    static final int DAYS_AHEAD = 7;
    /** Da bam mot nut thi nghi tung nay ngay (P6). */
    static final int REST_DAYS = 7;
    /** Khong bam gi thi nghi ngan hon (P6). */
    static final int REST_DAYS_UNANSWERED = 3;

    /**
     * Mot viec giu han (T4): task la co han rieng, hoac task cha ma cac subtask lay han theo.
     *
     * @param parentTitle ten task cha neu la subtask, vi "Buổi 2" dung mot minh thi khong ro la viec gi
     * @param postponed so lan da doi han
     */
    record DueTask(
            Long id, String title, String parentTitle, Priority priority, LocalDateTime dueAt, int postponed) {
    }

    /** Mot su kien co gio. Chi co gio bat dau thi end bang start. */
    record TimedEvent(Long id, String title, LocalDateTime start, LocalDateTime end) {
    }

    /**
     * Mot dieu dang nhac.
     *
     * @param situation cung tinh huong thi cung chuoi nay; doi han hay doi gio thi chuoi doi theo (P6)
     */
    record Found(
            SuggestionKind kind, String situation, String message, Long taskId, Long eventId, Long otherEventId) {
    }

    /** Mot lan da neu, de tinh thoi gian nghi. */
    record Shown(String situation, LocalDate day, boolean answered) {
    }

    private SuggestionRules() {
    }

    /**
     * Moi dieu dang nhac, theo thu tu chon (P5).
     *
     * @param dueCounts so viec den han tung ngay (T11)
     * @param events cac su kien co gio, tu bay gio den het ngay today + {@link #DAYS_AHEAD}
     */
    static List<Found> detect(
            SuggestionSettings settings,
            Collection<DueTask> tasks,
            Map<LocalDate, Integer> dueCounts,
            Collection<TimedEvent> events,
            LocalDate today) {
        List<DueTask> byUrgency = tasks.stream()
                .sorted(Comparator.comparing((DueTask task) -> task.priority().code())
                        .thenComparing(DueTask::dueAt)
                        .thenComparing(DueTask::id))
                .toList();
        List<Found> found = new ArrayList<>();
        if (settings.isOn(SuggestionKind.CLASH)) {
            found.addAll(clashes(events));
        }
        if (settings.isOn(SuggestionKind.BUSY_DAY)) {
            found.addAll(busyDays(dueCounts, settings.busyDayTasks(), today));
        }
        if (settings.isOn(SuggestionKind.POSTPONED)) {
            byUrgency.stream()
                    .filter(task -> isPostponed(settings, task))
                    .map(SuggestionRules::postponed)
                    .forEach(found::add);
        }
        if (settings.isOn(SuggestionKind.OVERDUE)) {
            byUrgency.stream()
                    .filter(task -> daysLate(task, today) >= settings.overdueDays())
                    .filter(task -> !isPostponed(settings, task))
                    .map(task -> overdue(task, daysLate(task, today)))
                    .forEach(found::add);
        }
        return found;
    }

    /** Toi da {@link #PER_MORNING} dieu dau tien khong con dang nghi (P5, P6). */
    static List<Found> choose(List<Found> found, Collection<Shown> shown, LocalDate today) {
        Set<String> resting = shown.stream()
                .filter(last -> today.isBefore(
                        last.day().plusDays(last.answered() ? REST_DAYS : REST_DAYS_UNANSWERED)))
                .map(Shown::situation)
                .collect(Collectors.toSet());
        return found.stream().filter(item -> !resting.contains(item.situation())).limit(PER_MORNING).toList();
    }

    // ---- Trung gio ----

    /** Moi cap su kien chong gio, ngay gan truoc. */
    private static List<Found> clashes(Collection<TimedEvent> events) {
        List<TimedEvent> byStart = events.stream()
                .sorted(Comparator.comparing(TimedEvent::start).thenComparing(TimedEvent::id))
                .toList();
        List<Found> found = new ArrayList<>();
        for (int later = 1; later < byStart.size(); later++) {
            TimedEvent second = byStart.get(later);
            for (TimedEvent first : byStart.subList(0, later)) {
                // Cung gio bat dau la trung, ke ca khi mot su kien dai 0 phut.
                if (second.start().isBefore(first.end()) || second.start().equals(first.start())) {
                    found.add(clash(first, second));
                }
            }
        }
        return found;
    }

    private static Found clash(TimedEvent first, TimedEvent second) {
        LocalDate day = second.start().toLocalDate();
        return new Found(
                SuggestionKind.CLASH,
                "EVENTS " + times(first) + " " + times(second),
                WorkText.shortDay(day) + ": " + timed(first, day) + " trùng giờ với " + timed(second, day) + ".",
                null,
                first.id(),
                second.id());
    }

    private static String times(TimedEvent event) {
        return event.id() + "@" + event.start() + "/" + event.end();
    }

    /** Họp nhóm (15:00–16:30); dau nao roi vao ngay khac thi ghi them ngay: Trực đêm (22:00 → 06:00 06/01). */
    private static String timed(TimedEvent event, LocalDate day) {
        String start = moment(event.start(), day);
        if (event.end().equals(event.start())) {
            return event.title() + " (" + start + ")";
        }
        boolean oneDay = event.start().toLocalDate().equals(event.end().toLocalDate());
        return event.title() + " (" + start + (oneDay ? "–" : " → ") + moment(event.end(), day) + ")";
    }

    private static String moment(LocalDateTime at, LocalDate day) {
        String time = WorkText.time(at.toLocalTime());
        return at.toLocalDate().equals(day) ? time : time + " " + WorkText.shortDate(at.toLocalDate());
    }

    // ---- Don viec ----

    private static List<Found> busyDays(Map<LocalDate, Integer> dueCounts, int threshold, LocalDate today) {
        return today.datesUntil(today.plusDays(DAYS_AHEAD + 1))
                .filter(day -> dueCounts.getOrDefault(day, 0) >= threshold)
                .map(day -> new Found(
                        SuggestionKind.BUSY_DAY,
                        "DAY " + day,
                        WorkText.shortDay(day) + " có " + dueCounts.get(day) + " việc cùng đến hạn.",
                        null,
                        null,
                        null))
                .toList();
    }

    // ---- Doi nhieu lan va qua han lau ----

    /** Viec khop ca hai luat thi chi ra Doi nhieu lan: de nghi doi them lan nua la vo ich (P4). */
    private static boolean isPostponed(SuggestionSettings settings, DueTask task) {
        return settings.isOn(SuggestionKind.POSTPONED) && task.postponed() >= settings.postponedTimes();
    }

    private static long daysLate(DueTask task, LocalDate today) {
        return ChronoUnit.DAYS.between(task.dueAt().toLocalDate(), today);
    }

    private static Found postponed(DueTask task) {
        return aboutTask(SuggestionKind.POSTPONED, task,
                "đã dời " + task.postponed() + " lần, hạn hiện tại là " + dueDate(task));
    }

    private static Found overdue(DueTask task, long days) {
        return aboutTask(SuggestionKind.OVERDUE, task, "quá hạn " + days + " ngày, hạn là " + dueDate(task));
    }

    private static String dueDate(DueTask task) {
        return WorkText.shortDate(task.dueAt().toLocalDate());
    }

    /** Tinh huong la viec cung han cua no, khong kem ten luat: da nghi thi nghi voi ca hai luat (P6). */
    private static Found aboutTask(SuggestionKind kind, DueTask task, String reason) {
        String title = task.parentTitle() == null
                ? task.title()
                : task.title() + " (thuộc \"" + task.parentTitle() + "\")";
        return new Found(
                kind, "TASK " + task.id() + "@" + task.dueAt(), title + " " + reason + ".", task.id(), null, null);
    }
}
