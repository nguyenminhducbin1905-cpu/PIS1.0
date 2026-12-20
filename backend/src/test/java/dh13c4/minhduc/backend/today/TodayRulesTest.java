package dh13c4.minhduc.backend.today;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayRules.DayDue;
import dh13c4.minhduc.backend.today.TodayRules.DueSource;
import dh13c4.minhduc.backend.today.TodayRules.EventRow;
import dh13c4.minhduc.backend.today.TodayRules.Placement;
import dh13c4.minhduc.backend.today.TodayRules.Result;
import dh13c4.minhduc.backend.today.TodayRules.Section;
import dh13c4.minhduc.backend.today.TodayRules.TaskRow;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Luat trang Hom nay (SRS T3 den T7): test thuan, khong Spring, khong CSDL. "Bay gio" la 10:00 thu Tu 14/07/2032 theo
 * gio Viet Nam; moi moc viet bang gio dia phuong de doc thang ranh gioi ngay.
 */
class TodayRulesTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Instant NOW = at("2032-07-14T10:00");

    private final List<TaskRow> tasks = new ArrayList<>();
    private final List<EventRow> events = new ArrayList<>();

    private static Instant at(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(ZONE).toInstant();
    }

    private void task(long id, TaskStatus status, String due) {
        add(id, null, status, Priority.MEDIUM, due, null, false);
    }

    private void add(
            long id, Long parent, TaskStatus status, Priority priority, String due, String completed, boolean closed) {
        tasks.add(new TaskRow(
                id,
                parent,
                status,
                priority,
                due == null ? null : at(due),
                completed == null ? null : at(completed),
                closed));
    }

    private Result classify() {
        return TodayRules.classify(tasks, events, NOW, ZONE);
    }

    private Section sectionOf(long id) {
        return classify().placements().stream()
                .filter(placement -> placement.taskId() == id)
                .map(Placement::section)
                .findFirst()
                .orElse(null);
    }

    private Placement placementOf(long id) {
        return classify().placements().stream().filter(placement -> placement.taskId() == id).findFirst().orElseThrow();
    }

    // ---- T5: ranh gioi cac muc ----

    @Test
    void dueBeforeNowIsOverdue() {
        task(1, TaskStatus.TODO, "2032-07-14T09:59");
        task(2, TaskStatus.TODO, "2032-07-01T23:59");
        assertThat(sectionOf(1)).isEqualTo(Section.OVERDUE);
        assertThat(sectionOf(2)).isEqualTo(Section.OVERDUE);
        assertThat(placementOf(1).overdue()).isTrue();
    }

    @Test
    void dueExactlyNowOrLaterTodayIsDueToday() {
        task(1, TaskStatus.TODO, "2032-07-14T10:00");
        task(2, TaskStatus.TODO, "2032-07-14T23:59");
        assertThat(sectionOf(1)).isEqualTo(Section.DUE_TODAY);
        assertThat(sectionOf(2)).isEqualTo(Section.DUE_TODAY);
        assertThat(placementOf(2).overdue()).isFalse();
    }

    @Test
    void nextDaysRunFromTomorrowToTheSameWeekdayNextWeekInclusive() {
        task(1, TaskStatus.TODO, "2032-07-15T00:00");
        task(2, TaskStatus.TODO, "2032-07-21T23:59");
        task(3, TaskStatus.TODO, "2032-07-22T00:00");
        assertThat(sectionOf(1)).isEqualTo(Section.NEXT_DAYS);
        assertThat(sectionOf(2)).isEqualTo(Section.NEXT_DAYS);
        assertThat(sectionOf(3)).isNull();
    }

    @Test
    void todoWithoutDueIsNotShown() {
        task(1, TaskStatus.TODO, null);
        assertThat(classify().placements()).isEmpty();
    }

    @Test
    void inProgressBeyondTheWindowOrWithoutDueIsInProgress() {
        task(1, TaskStatus.IN_PROGRESS, "2032-08-04T23:59");
        task(2, TaskStatus.IN_PROGRESS, null);
        assertThat(sectionOf(1)).isEqualTo(Section.IN_PROGRESS);
        assertThat(sectionOf(2)).isEqualTo(Section.IN_PROGRESS);
    }

    @Test
    void inProgressWithANearDueGoesToTheDueSectionOnly() {
        task(1, TaskStatus.IN_PROGRESS, "2032-07-13T23:59");
        task(2, TaskStatus.IN_PROGRESS, "2032-07-16T23:59");
        assertThat(sectionOf(1)).isEqualTo(Section.OVERDUE);
        assertThat(sectionOf(2)).isEqualTo(Section.NEXT_DAYS);
        assertThat(classify().in(Section.IN_PROGRESS)).isEmpty();
    }

    // ---- T3: task duoc xet ----

    @Test
    void doneAndCancelledAreNotShown() {
        task(1, TaskStatus.DONE, "2032-07-13T23:59");
        task(2, TaskStatus.CANCELLED, "2032-07-14T23:59");
        assertThat(classify().placements()).isEmpty();
    }

    @Test
    void onlyLeavesAreShownAndParentWithOnlyCancelledChildrenIsALeaf() {
        add(1, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-14T23:59", null, false);
        add(2, 1L, TaskStatus.TODO, Priority.MEDIUM, "2032-07-14T20:00", null, false);
        add(3, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-14T23:59", null, false);
        add(4, 3L, TaskStatus.CANCELLED, Priority.MEDIUM, null, null, false);
        assertThat(sectionOf(1)).isNull();
        assertThat(sectionOf(2)).isEqualTo(Section.DUE_TODAY);
        assertThat(sectionOf(3)).isEqualTo(Section.DUE_TODAY);
    }

    @Test
    void tasksInAClosedProjectOrGoalAreNotShown() {
        add(1, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-13T23:59", null, true);
        assertThat(classify().placements()).isEmpty();
    }

    @Test
    void openSubtaskOfACancelledParentIsNotShown() {
        add(1, null, TaskStatus.CANCELLED, Priority.MEDIUM, "2032-07-14T23:59", null, false);
        add(2, 1L, TaskStatus.TODO, Priority.MEDIUM, null, null, false);
        assertThat(classify().placements()).isEmpty();
    }

    // ---- T4: han hieu luc ----

    @Test
    void subtaskWithoutDueInheritsTheParentDue() {
        add(1, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-14T23:59", null, false);
        add(2, 1L, TaskStatus.TODO, Priority.MEDIUM, null, null, false);
        Placement placement = placementOf(2);
        assertThat(placement.section()).isEqualTo(Section.DUE_TODAY);
        assertThat(placement.effectiveDueAt()).isEqualTo(at("2032-07-14T23:59"));
        assertThat(placement.dueSource()).isEqualTo(DueSource.PARENT);
    }

    @Test
    void subtaskOwnDueWinsOverTheParentDue() {
        add(1, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-20T23:59", null, false);
        add(2, 1L, TaskStatus.TODO, Priority.MEDIUM, "2032-07-14T07:00", null, false);
        Placement placement = placementOf(2);
        assertThat(placement.section()).isEqualTo(Section.OVERDUE);
        assertThat(placement.dueSource()).isEqualTo(DueSource.OWN);
    }

    @Test
    void subtaskAndParentWithoutDueHaveNoDue() {
        add(1, null, TaskStatus.TODO, Priority.MEDIUM, null, null, false);
        add(2, 1L, TaskStatus.IN_PROGRESS, Priority.MEDIUM, null, null, false);
        Placement placement = placementOf(2);
        assertThat(placement.section()).isEqualTo(Section.IN_PROGRESS);
        assertThat(placement.effectiveDueAt()).isNull();
        assertThat(placement.dueSource()).isNull();
    }

    // ---- T6: su kien hom nay ----

    @Test
    void taskLinkedToTodaysEventIsShownOnceInsideTheEvent() {
        task(1, TaskStatus.TODO, "2032-07-14T23:59");
        events.add(new EventRow(100L, 1L));
        Result result = classify();
        assertThat(result.placements()).hasSize(1);
        Placement placement = result.placements().getFirst();
        assertThat(placement.section()).isEqualTo(Section.EVENT);
        assertThat(placement.eventId()).isEqualTo(100L);
        assertThat(placement.overdue()).isFalse();
    }

    @Test
    void overdueTaskLinkedToTodaysEventStaysInTheEventWithTheOverdueFlag() {
        task(1, TaskStatus.TODO, "2032-07-12T23:59");
        events.add(new EventRow(100L, 1L));
        Placement placement = placementOf(1);
        assertThat(placement.section()).isEqualTo(Section.EVENT);
        assertThat(placement.overdue()).isTrue();
        assertThat(classify().in(Section.OVERDUE)).isEmpty();
    }

    @Test
    void taskWithoutDueLinkedToTodaysEventIsShown() {
        task(1, TaskStatus.TODO, null);
        events.add(new EventRow(100L, 1L));
        assertThat(sectionOf(1)).isEqualTo(Section.EVENT);
    }

    @Test
    void twoEventsLinkedToOneTaskPlaceItInTheFirstOnly() {
        task(1, TaskStatus.TODO, "2032-07-14T23:59");
        events.add(new EventRow(100L, 1L));
        events.add(new EventRow(101L, 1L));
        assertThat(classify().placements()).singleElement()
                .extracting(Placement::eventId).isEqualTo(100L);
    }

    @Test
    void eventsLinkedToClosedTasksOrParentsPlaceNothing() {
        task(1, TaskStatus.DONE, "2032-07-14T23:59");
        add(2, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-14T23:59", null, false);
        add(3, 2L, TaskStatus.TODO, Priority.MEDIUM, "2032-07-20T23:59", null, false);
        events.add(new EventRow(100L, 1L));
        events.add(new EventRow(101L, 2L));
        events.add(new EventRow(102L, null));
        Result result = classify();
        assertThat(result.in(Section.EVENT)).isEmpty();
        assertThat(result.placements()).extracting(Placement::taskId).containsExactly(3L);
    }

    // ---- Thu tu trong muc ----

    @Test
    void sectionsAreOrderedByDueThenPriorityThenId() {
        add(5, null, TaskStatus.TODO, Priority.LOW, "2032-07-13T08:00", null, false);
        add(4, null, TaskStatus.TODO, Priority.HIGH, "2032-07-13T08:00", null, false);
        add(3, null, TaskStatus.TODO, Priority.HIGH, "2032-07-13T08:00", null, false);
        add(2, null, TaskStatus.TODO, Priority.LOW, "2032-07-12T08:00", null, false);
        add(1, null, TaskStatus.IN_PROGRESS, Priority.HIGH, null, null, false);
        add(6, null, TaskStatus.IN_PROGRESS, Priority.LOW, "2032-09-01T08:00", null, false);
        assertThat(classify().in(Section.OVERDUE)).extracting(Placement::taskId).containsExactly(2L, 3L, 4L, 5L);
        assertThat(classify().in(Section.IN_PROGRESS)).extracting(Placement::taskId).containsExactly(6L, 1L);
    }

    // ---- T7: xong trong 7 ngay ----

    @Test
    void doneCountCoversSevenDaysIncludingTodayAndOnlyLeaves() {
        add(1, null, TaskStatus.DONE, Priority.MEDIUM, null, "2032-07-08T00:00", false);
        add(2, null, TaskStatus.DONE, Priority.MEDIUM, null, "2032-07-07T23:59", false);
        add(3, null, TaskStatus.DONE, Priority.MEDIUM, null, "2032-07-14T09:00", false);
        // Task cha DONE va con cua no: chi dem con.
        add(4, null, TaskStatus.DONE, Priority.MEDIUM, null, "2032-07-13T09:00", false);
        add(5, 4L, TaskStatus.DONE, Priority.MEDIUM, null, "2032-07-13T09:00", false);
        // La trong khoi da dong van duoc dem.
        add(6, null, TaskStatus.DONE, Priority.MEDIUM, null, "2032-07-10T09:00", true);
        add(7, null, TaskStatus.TODO, Priority.MEDIUM, null, null, false);
        assertThat(classify().doneInWindow()).isEqualTo(4);
    }

    // ---- T11: han task tren Lich ----

    private static final LocalDate FROM = LocalDate.parse("2032-07-10");
    private static final LocalDate TO = LocalDate.parse("2032-07-20");

    private Map<LocalDate, List<DayDue>> dueByDay(Map<LocalDate, List<EventRow>> eventsByDay) {
        return TodayRules.dueByDay(tasks, eventsByDay, FROM, TO, NOW, ZONE);
    }

    @Test
    void calendarListsTasksOnTheDayOfTheirDueWithinTheRange() {
        task(1, TaskStatus.TODO, "2032-07-16T23:59");
        task(2, TaskStatus.TODO, "2032-07-21T00:00");
        task(3, TaskStatus.TODO, "2032-07-09T23:59");
        task(4, TaskStatus.TODO, null);
        Map<LocalDate, List<DayDue>> result = dueByDay(Map.of());
        assertThat(result).containsOnlyKeys(LocalDate.parse("2032-07-16"));
        assertThat(result.get(LocalDate.parse("2032-07-16"))).extracting(DayDue::taskId).containsExactly(1L);
    }

    @Test
    void overdueTaskStaysOnItsOriginalDayOnly() {
        task(1, TaskStatus.TODO, "2032-07-12T09:00");
        Map<LocalDate, List<DayDue>> result = dueByDay(Map.of());
        assertThat(result).containsOnlyKeys(LocalDate.parse("2032-07-12"));
        assertThat(result.get(LocalDate.parse("2032-07-12")).getFirst().overdue()).isTrue();
    }

    @Test
    void calendarUsesTheSameTasksAndInheritedDueAsToday() {
        add(1, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-15T23:59", null, false);
        add(2, 1L, TaskStatus.TODO, Priority.MEDIUM, null, null, false);
        add(3, null, TaskStatus.DONE, Priority.MEDIUM, "2032-07-15T10:00", "2032-07-13T10:00", false);
        add(4, null, TaskStatus.TODO, Priority.MEDIUM, "2032-07-15T10:00", null, true);
        List<DayDue> day = dueByDay(Map.of()).get(LocalDate.parse("2032-07-15"));
        assertThat(day).extracting(DayDue::taskId).containsExactly(2L);
        assertThat(day.getFirst().dueSource()).isEqualTo(DueSource.PARENT);
    }

    @Test
    void taskLinkedToAnEventOnItsDueDayCarriesTheFirstEvent() {
        task(1, TaskStatus.TODO, "2032-07-15T23:59");
        task(2, TaskStatus.TODO, "2032-07-15T20:00");
        Map<LocalDate, List<EventRow>> events = Map.of(
                LocalDate.parse("2032-07-15"), List.of(new EventRow(100L, 1L), new EventRow(101L, 1L)),
                LocalDate.parse("2032-07-16"), List.of(new EventRow(102L, 2L)));
        List<DayDue> day = dueByDay(events).get(LocalDate.parse("2032-07-15"));
        assertThat(day).extracting(DayDue::taskId).containsExactly(2L, 1L);
        assertThat(day).extracting(DayDue::eventId).containsExactly(null, 100L);
    }

    @Test
    void calendarDayIsOrderedByDueThenPriorityThenId() {
        add(3, null, TaskStatus.TODO, Priority.LOW, "2032-07-15T08:00", null, false);
        add(2, null, TaskStatus.TODO, Priority.HIGH, "2032-07-15T08:00", null, false);
        add(1, null, TaskStatus.TODO, Priority.LOW, "2032-07-15T23:59", null, false);
        assertThat(dueByDay(Map.of()).get(LocalDate.parse("2032-07-15")))
                .extracting(DayDue::taskId).containsExactly(2L, 3L, 1L);
    }
}
