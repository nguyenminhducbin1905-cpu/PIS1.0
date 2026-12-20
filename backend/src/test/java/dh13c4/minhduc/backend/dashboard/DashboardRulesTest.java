package dh13c4.minhduc.backend.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.dashboard.DashboardRules.Outcome;
import dh13c4.minhduc.backend.dashboard.DashboardRules.Outcomes;
import dh13c4.minhduc.backend.dashboard.DashboardRules.PostponedTask;
import dh13c4.minhduc.backend.dashboard.DashboardRules.ProjectOutcomes;
import dh13c4.minhduc.backend.dashboard.DashboardRules.RescheduleRow;
import dh13c4.minhduc.backend.dashboard.DashboardRules.Result;
import dh13c4.minhduc.backend.dashboard.DashboardRules.TaskRow;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayRules;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Luat thong ke (SRS S3 den S10): test thuan, khong Spring, khong CSDL. "Bay gio" la 10:00 thu Tu 14/07/2032 gio Viet
 * Nam; ky mac dinh 08/07 den 14/07. Moi moc viet bang gio dia phuong.
 */
class DashboardRulesTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Instant NOW = at("2032-07-14T10:00");
    private static final LocalDate FROM = LocalDate.parse("2032-07-08");
    private static final LocalDate TO = LocalDate.parse("2032-07-14");
    private static final String CREATED = "2032-07-01T08:00";

    private final List<TaskRow> tasks = new ArrayList<>();
    private final List<RescheduleRow> reschedules = new ArrayList<>();

    private static Instant at(String local) {
        return local == null ? null : LocalDateTime.parse(local).atZone(ZONE).toInstant();
    }

    /** Task o Inbox, tao truoc ky. */
    private TaskRow task(long id, Long parent, TaskStatus status, String due, String closedAt) {
        return add(id, parent, null, status, due, CREATED, closedAt, false);
    }

    private TaskRow add(long id, Long parent, Long project, TaskStatus status, String due, String created,
            String closedAt, boolean containerClosed) {
        TaskRow row = new TaskRow(id, parent, project, status, at(due), at(created),
                status == TaskStatus.DONE ? at(closedAt) : null,
                status == TaskStatus.CANCELLED ? at(closedAt) : null,
                containerClosed);
        tasks.add(row);
        return row;
    }

    private void moved(long taskId, String from, String to, String when) {
        reschedules.add(new RescheduleRow(taskId, at(from), at(to), at(when)));
    }

    private Result compute() {
        return DashboardRules.compute(tasks, reschedules, Map.of(1L, "TOEIC", 2L, "Thể dục"), FROM, TO, NOW, ZONE);
    }

    private Outcome outcomeOf(long id) {
        TaskRow task = tasks.stream().filter(row -> row.id() == id).findFirst().orElseThrow();
        Result before = compute();
        tasks.remove(task);
        Result without = compute();
        tasks.add(task);
        Outcomes a = before.outcomes();
        Outcomes b = without.outcomes();
        if (a.onTimeNotPostponed() != b.onTimeNotPostponed()) {
            return Outcome.ON_TIME_NOT_POSTPONED;
        }
        if (a.onTimePostponed() != b.onTimePostponed()) {
            return Outcome.ON_TIME_POSTPONED;
        }
        if (a.late() != b.late()) {
            return Outcome.LATE;
        }
        if (a.overdueOpen() != b.overdueOpen()) {
            return Outcome.OVERDUE_OPEN;
        }
        if (a.cancelledAfterDue() != b.cancelledAfterDue()) {
            return Outcome.CANCELLED_AFTER_DUE;
        }
        if (a.cancelledBeforeDue() != b.cancelledBeforeDue()) {
            return Outcome.CANCELLED_BEFORE_DUE;
        }
        if (a.notYetDue() != b.notYetDue()) {
            return Outcome.NOT_YET_DUE;
        }
        return null;
    }

    // ---- S5: dinh nghia doi han ----

    @Test
    void onlyAMoveToALaterDayIsAPostponement() {
        assertThat(postponed("2032-07-10T23:59", "2032-07-11T08:00")).isTrue();
        assertThat(postponed("2032-07-10T23:59", "2032-07-10T18:00")).as("sua gio cung ngay").isFalse();
        assertThat(postponed("2032-07-10T08:00", "2032-07-10T23:59")).as("muon hon nhung cung ngay").isFalse();
        assertThat(postponed("2032-07-12T08:00", "2032-07-10T08:00")).as("keo som").isFalse();
        assertThat(postponed(null, "2032-07-10T08:00")).as("dat han lan dau").isFalse();
        assertThat(postponed("2032-07-10T08:00", null)).as("bo han").isFalse();
        // Ngay theo gio Viet Nam, khong theo UTC: 23:00 -> 06:00 hom sau la sang ngay moi (UTC van cung ngay 16:00 -> 23:00).
        assertThat(postponed("2032-07-10T23:00", "2032-07-11T06:00")).isTrue();
    }

    private static boolean postponed(String from, String to) {
        return DashboardRules.isPostponement(new RescheduleRow(1L, at(from), at(to), NOW), ZONE);
    }

    // ---- S4: task duoc tinh ----

    @Test
    void parentsAreNotCountedButACancelledPlanCountsOnlyItsSessions() {
        task(1, null, TaskStatus.TODO, null, null);
        task(2, 1L, TaskStatus.DONE, null, "2032-07-10T09:00");
        // Ke hoach da huy: cha va 3 buoi cung bi huy (R6); cha thanh la theo R5 nhung khong duoc tinh.
        task(10, null, TaskStatus.CANCELLED, "2032-07-12T23:59", "2032-07-13T09:00");
        task(11, 10L, TaskStatus.CANCELLED, null, "2032-07-13T09:00");
        task(12, 10L, TaskStatus.CANCELLED, null, "2032-07-13T09:00");
        task(13, 10L, TaskStatus.CANCELLED, null, "2032-07-13T09:00");
        // Cha da huy ma con mot con DONE: cha khong phai la (con du dieu kien).
        task(20, null, TaskStatus.CANCELLED, null, "2032-07-13T09:00");
        task(21, 20L, TaskStatus.DONE, null, "2032-07-12T09:00");
        // Cha co moi con da huy nhung chinh no dang mo: hoat dong nhu la (R5), duoc tinh.
        task(30, null, TaskStatus.TODO, null, null);
        task(31, 30L, TaskStatus.CANCELLED, null, "2032-07-09T09:00");

        assertThat(DashboardRules.countedIds(tasks)).containsExactlyInAnyOrder(2L, 11L, 12L, 13L, 21L, 30L, 31L);
        assertThat(compute().outcomes().cancelledAfterDue()).as("3 buoi, khong phai 4").isEqualTo(3);
    }

    // ---- S3: ngay va phut ----

    @Test
    void anEarlyMorningCompletionLandsOnTheLocalDay() {
        // 05:30 gio Viet Nam = 22:30 UTC hom truoc.
        task(1, null, TaskStatus.DONE, null, "2032-07-12T05:30");
        assertThat(compute().flow().days())
                .filteredOn(day -> day.done() > 0)
                .singleElement()
                .satisfies(day -> assertThat(day.date()).isEqualTo(LocalDate.parse("2032-07-12")));
    }

    @Test
    void secondsDoNotMakeATaskLate() {
        tasks.add(new TaskRow(1L, null, null, TaskStatus.DONE, at("2032-07-12T23:59"), at(CREATED),
                at("2032-07-12T23:59").plusSeconds(40), null, false));
        task(2, null, TaskStatus.DONE, "2032-07-12T23:59", "2032-07-13T00:00");
        assertThat(outcomeOf(1)).isEqualTo(Outcome.ON_TIME_NOT_POSTPONED);
        assertThat(outcomeOf(2)).isEqualTo(Outcome.LATE);
    }

    // ---- S7: cac nhom cua khoi 2 ----

    @Test
    void everyTaskWithADueInThePeriodLandsInExactlyOneGroup() {
        task(1, null, TaskStatus.DONE, "2032-07-10T23:59", "2032-07-10T20:00");
        task(2, null, TaskStatus.DONE, "2032-07-10T23:59", "2032-07-11T07:00");
        task(3, null, TaskStatus.TODO, "2032-07-13T23:59", null);
        task(4, null, TaskStatus.IN_PROGRESS, "2032-07-14T09:59", null);
        task(5, null, TaskStatus.CANCELLED, "2032-07-09T23:59", "2032-07-11T08:00");
        task(6, null, TaskStatus.CANCELLED, "2032-07-12T23:59", "2032-07-11T08:00");
        task(7, null, TaskStatus.TODO, "2032-07-14T23:59", null);
        // Xong som, han chua toi: van tinh (S7), khong doi toi luc han qua.
        task(8, null, TaskStatus.DONE, "2032-07-14T23:59", "2032-07-14T09:00");
        // Han ngoai ky, khong co han: khong o khoi 2.
        task(9, null, TaskStatus.TODO, "2032-07-07T23:59", null);
        task(10, null, TaskStatus.DONE, null, "2032-07-12T09:00");

        assertThat(outcomeOf(1)).isEqualTo(Outcome.ON_TIME_NOT_POSTPONED);
        assertThat(outcomeOf(2)).isEqualTo(Outcome.LATE);
        assertThat(outcomeOf(3)).isEqualTo(Outcome.OVERDUE_OPEN);
        assertThat(outcomeOf(4)).isEqualTo(Outcome.OVERDUE_OPEN);
        assertThat(outcomeOf(5)).isEqualTo(Outcome.CANCELLED_AFTER_DUE);
        assertThat(outcomeOf(6)).isEqualTo(Outcome.CANCELLED_BEFORE_DUE);
        assertThat(outcomeOf(7)).isEqualTo(Outcome.NOT_YET_DUE);
        assertThat(outcomeOf(8)).isEqualTo(Outcome.ON_TIME_NOT_POSTPONED);
        assertThat(outcomeOf(9)).isNull();
        assertThat(outcomeOf(10)).isNull();

        Outcomes outcomes = compute().outcomes();
        assertThat(outcomes.denominator()).isEqualTo(6);
        assertThat(outcomes.total()).isEqualTo(8);
    }

    @Test
    void onTimeIsSplitByWhetherTheDueWasEverPostponed() {
        task(1, null, TaskStatus.DONE, "2032-07-12T08:00", "2032-07-12T07:00");
        moved(1, "2032-07-11T23:59", "2032-07-12T08:00", "2032-07-11T22:00");
        // Chi sua gio trong ngay: khong phai doi.
        task(2, null, TaskStatus.DONE, "2032-07-12T18:00", "2032-07-12T17:00");
        moved(2, "2032-07-12T23:59", "2032-07-12T18:00", "2032-07-10T09:00");
        // Subtask lay han cua cha (T4): xet lich su doi han cua cha (S5); doi tu truoc ky van tinh.
        task(3, null, TaskStatus.TODO, "2032-07-13T23:59", null);
        task(4, 3L, TaskStatus.DONE, null, "2032-07-13T10:00");
        moved(3, "2032-06-30T23:59", "2032-07-13T23:59", "2032-06-29T09:00");

        assertThat(outcomeOf(1)).isEqualTo(Outcome.ON_TIME_POSTPONED);
        assertThat(outcomeOf(2)).isEqualTo(Outcome.ON_TIME_NOT_POSTPONED);
        assertThat(outcomeOf(4)).isEqualTo(Outcome.ON_TIME_POSTPONED);
    }

    // ---- S10: ty le ----

    @Test
    void ratesNeedTenTasksInTheDenominator() {
        for (long id = 1; id <= 9; id++) {
            task(id, null, TaskStatus.DONE, "2032-07-10T23:59", "2032-07-10T08:00");
        }
        assertThat(compute().outcomes().denominator()).isEqualTo(9);
        assertThat(compute().outcomes().onTimeRate()).as("chua du du lieu").isNull();

        task(10, null, TaskStatus.CANCELLED, "2032-07-10T23:59", "2032-07-11T08:00");
        task(11, null, TaskStatus.DONE, "2032-07-11T23:59", "2032-07-11T08:00");
        moved(11, "2032-07-10T23:59", "2032-07-11T23:59", "2032-07-10T22:00");
        Outcomes outcomes = compute().outcomes();
        assertThat(outcomes.denominator()).isEqualTo(11);
        assertThat(outcomes.onTimeRate()).as("10/11 = 90,9").isEqualTo(91);
        assertThat(outcomes.strictOnTimeRate()).as("9/11 = 81,8").isEqualTo(82);
        assertThat(DashboardRules.percent(1, 8)).isNull();
        assertThat(DashboardRules.percent(1, 200)).as("0,5 lam tron len").isEqualTo(1);
    }

    // ---- S8: bang theo Project ----

    @Test
    void projectRowsAreSortedByDenominatorThenNameWithInboxAsItsOwnRow() {
        add(1, null, 2L, TaskStatus.DONE, "2032-07-10T23:59", CREATED, "2032-07-10T08:00", false);
        add(2, null, 1L, TaskStatus.DONE, "2032-07-10T23:59", CREATED, "2032-07-10T08:00", true);
        add(3, null, 1L, TaskStatus.TODO, "2032-07-11T23:59", CREATED, null, true);
        add(4, null, null, TaskStatus.TODO, "2032-07-11T23:59", CREATED, null, false);
        add(5, null, 2L, TaskStatus.TODO, "2032-07-14T23:59", CREATED, null, false);

        List<ProjectOutcomes> rows = compute().projects();
        assertThat(rows).extracting(ProjectOutcomes::projectId).containsExactly(1L, 2L, null);
        assertThat(rows.get(0).outcomes().denominator()).isEqualTo(2);
        assertThat(rows.get(1).outcomes().total()).as("Project co task chua toi han van co dong").isEqualTo(2);
    }

    // ---- S6: dong chay ----

    @Test
    void flowCountsCreatedDoneCancelledNetAndOpenTasks() {
        add(1, null, null, TaskStatus.DONE, null, "2032-07-09T08:00", "2032-07-10T08:00", false);
        add(2, null, null, TaskStatus.TODO, null, "2032-07-09T09:00", null, false);
        add(3, null, null, TaskStatus.CANCELLED, null, "2032-07-01T09:00", "2032-07-12T09:00", false);
        add(4, null, 1L, TaskStatus.IN_PROGRESS, null, "2032-07-01T09:00", null, true);
        // Ngoai ky: tao va xong truoc 08/07.
        add(5, null, null, TaskStatus.DONE, null, "2032-07-01T09:00", "2032-07-02T09:00", false);

        var flow = compute().flow();
        assertThat(flow.days()).hasSize(7);
        assertThat(flow.created()).isEqualTo(2);
        assertThat(flow.done()).isEqualTo(1);
        assertThat(flow.cancelled()).isEqualTo(1);
        assertThat(flow.net()).isEqualTo(0);
        assertThat(flow.openNow()).isEqualTo(2);
        assertThat(flow.openInClosedBlocks()).isEqualTo(1);
    }

    @Test
    void doneInTheLastSevenDaysMatchesTheTodayPage() {
        task(1, null, TaskStatus.DONE, null, "2032-07-08T00:10");
        task(2, null, TaskStatus.DONE, null, "2032-07-07T23:59");
        task(3, null, TaskStatus.DONE, null, "2032-07-14T09:59");
        task(4, null, TaskStatus.TODO, null, null);
        task(5, 4L, TaskStatus.DONE, null, "2032-07-12T09:00");
        task(6, 4L, TaskStatus.TODO, null, null);
        task(7, null, TaskStatus.CANCELLED, null, "2032-07-12T09:00");
        task(8, 7L, TaskStatus.DONE, null, "2032-07-11T09:00");

        List<TodayRules.TaskRow> todayRows = tasks.stream()
                .map(row -> new TodayRules.TaskRow(row.id(), row.parentTaskId(), row.status(), Priority.MEDIUM,
                        row.dueAt(), row.completedAt(), row.containerClosed()))
                .toList();
        long todayDone = TodayRules.classify(todayRows, List.of(), NOW, ZONE).doneInWindow();

        assertThat((long) compute().flow().done()).isEqualTo(todayDone).isEqualTo(4L);
    }

    // ---- S9: doi han ----

    @Test
    void postponementsCountMovesInThePeriodAndListTheMostMovedTasks() {
        task(1, null, TaskStatus.TODO, "2032-07-20T23:59", null);
        task(2, null, TaskStatus.TODO, null, null);
        task(3, 2L, TaskStatus.TODO, "2032-07-20T23:59", null);
        moved(1, "2032-07-09T23:59", "2032-07-10T23:59", "2032-07-09T20:00");
        moved(1, "2032-07-10T23:59", "2032-07-12T23:59", "2032-07-10T20:00");
        moved(3, "2032-07-12T23:59", "2032-07-20T23:59", "2032-07-12T20:00");
        // Task cha cung duoc dem (S5).
        moved(2, "2032-07-12T23:59", "2032-07-13T23:59", "2032-07-12T21:00");
        // Khong tinh: sua gio cung ngay, va lan doi truoc ky.
        moved(1, "2032-07-12T23:59", "2032-07-12T08:00", "2032-07-11T20:00");
        moved(3, "2032-07-01T23:59", "2032-07-12T23:59", "2032-07-01T20:00");

        var postponements = compute().postponements();
        assertThat(postponements.count()).isEqualTo(4);
        assertThat(postponements.tasks()).isEqualTo(3);
        assertThat(postponements.top()).extracting(PostponedTask::taskId).containsExactly(1L, 2L, 3L);
        assertThat(postponements.top().getFirst().count()).isEqualTo(2);
    }

    @Test
    void theTopListStopsAtFive() {
        for (long id = 1; id <= 7; id++) {
            task(id, null, TaskStatus.TODO, "2032-07-20T23:59", null);
            moved(id, "2032-07-10T23:59", "2032-07-11T23:59", "2032-07-10T20:00");
        }
        assertThat(compute().postponements().top()).extracting(PostponedTask::taskId)
                .containsExactly(1L, 2L, 3L, 4L, 5L);
    }
}
