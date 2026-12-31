package dh13c4.minhduc.backend.suggestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dh13c4.minhduc.backend.suggestion.SuggestionRules.DueTask;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.Found;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.Shown;
import dh13c4.minhduc.backend.suggestion.SuggestionRules.TimedEvent;
import dh13c4.minhduc.backend.task.Priority;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Bon luat phat hien, cau de xuat, tran moi sang va thoi gian nghi (SRS P4 den P6). Khong Spring, khong DB. */
class SuggestionRulesTest {

    /** Thu Sau 01/01/2027. */
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 1);

    // ---- Trung gio ----

    @Test
    void twoOverlappingEventsClashAndTheSentenceNamesBothWithTheirTimes() {
        List<Found> found = clashes(
                event(2, "Gặp cô", "2027-01-05T16:00", "2027-01-05T17:00"),
                event(1, "Họp nhóm", "2027-01-05T15:00", "2027-01-05T16:30"));

        assertThat(found).singleElement().satisfies(item -> {
            assertThat(item.kind()).isEqualTo(SuggestionKind.CLASH);
            assertThat(item.message())
                    .isEqualTo("Thứ Ba 05/01: Họp nhóm (15:00–16:30) trùng giờ với Gặp cô (16:00–17:00).");
            assertThat(item.eventId()).isEqualTo(1L);
            assertThat(item.otherEventId()).isEqualTo(2L);
            assertThat(item.taskId()).isNull();
        });
    }

    @Test
    void backToBackEventsDoNotClash() {
        assertThat(clashes(
                event(1, "Họp nhóm", "2027-01-05T15:00", "2027-01-05T16:00"),
                event(2, "Gặp cô", "2027-01-05T16:00", "2027-01-05T17:00"))).isEmpty();
    }

    /** Su kien chi co gio bat dau: xet dung thoi diem do (P4). */
    @Test
    void anEventWithOnlyAStartTimeClashesWhenItFallsInsideTheOther() {
        TimedEvent meeting = event(1, "Họp nhóm", "2027-01-05T15:00", "2027-01-05T16:00");

        assertThat(clashes(meeting, event(2, "Gọi mẹ", "2027-01-05T15:30", "2027-01-05T15:30")))
                .extracting(Found::message)
                .containsExactly("Thứ Ba 05/01: Họp nhóm (15:00–16:00) trùng giờ với Gọi mẹ (15:30).");
        assertThat(clashes(meeting, event(2, "Gọi mẹ", "2027-01-05T15:00", "2027-01-05T15:00"))).hasSize(1);
        // Id nho hon thi dung truoc trong cap, ke ca khi no dai 0 phut.
        assertThat(clashes(meeting, event(0, "Gọi mẹ", "2027-01-05T15:00", "2027-01-05T15:00"))).hasSize(1);
        assertThat(clashes(meeting, event(2, "Gọi mẹ", "2027-01-05T16:00", "2027-01-05T16:00"))).isEmpty();
        assertThat(clashes(meeting, event(2, "Gọi mẹ", "2027-01-05T14:59", "2027-01-05T14:59"))).isEmpty();
    }

    @Test
    void anEventThatCrossesMidnightShowsTheOtherDate() {
        assertThat(clashes(
                event(1, "Trực đêm", "2027-01-05T22:00", "2027-01-06T06:00"),
                event(2, "Chạy bộ", "2027-01-06T05:30", "2027-01-06T06:30"),
                event(3, "Xem phim", "2027-01-05T21:00", "2027-01-05T22:30")))
                .extracting(Found::message)
                .containsExactly(
                        "Thứ Ba 05/01: Xem phim (21:00–22:30) trùng giờ với Trực đêm (22:00 → 06:00 06/01).",
                        "Thứ Tư 06/01: Trực đêm (22:00 05/01 → 06:00) trùng giờ với Chạy bộ (05:30–06:30).");
    }

    // ---- Don viec ----

    @Test
    void aDayWithSevenDueTasksIsBusyFromTodayToSevenDaysAhead() {
        List<Found> found = detect(all(), List.of(), Map.of(
                TODAY.minusDays(1), 9,
                TODAY, 7,
                TODAY.plusDays(1), 6,
                TODAY.plusDays(6), 8,
                TODAY.plusDays(7), 7,
                TODAY.plusDays(8), 9), List.of());

        assertThat(found).extracting(Found::kind).containsOnly(SuggestionKind.BUSY_DAY);
        assertThat(found).extracting(Found::message).containsExactly(
                "Thứ Sáu 01/01 có 7 việc cùng đến hạn.",
                "Thứ Năm 07/01 có 8 việc cùng đến hạn.",
                "Thứ Sáu 08/01 có 7 việc cùng đến hạn.");
        assertThat(found).allSatisfy(item -> assertThat(item.taskId()).isNull());
    }

    // ---- Doi nhieu lan va qua han lau ----

    @Test
    void aTaskPostponedThreeTimesIsReported() {
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2027-01-08T23:59", 4))).singleElement()
                .satisfies(item -> {
                    assertThat(item.kind()).isEqualTo(SuggestionKind.POSTPONED);
                    assertThat(item.message()).isEqualTo("Viết CV đã dời 4 lần, hạn hiện tại là 08/01.");
                    assertThat(item.taskId()).isEqualTo(1L);
                    assertThat(item.eventId()).isNull();
                });
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2027-01-08T23:59", 3))).hasSize(1);
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2027-01-08T23:59", 2))).isEmpty();
    }

    /** Dem theo ngay lich, khong theo so gio: han 23:59 ngay 29/12 la qua 3 ngay khi sang ngay 01/01. */
    @Test
    void aTaskWhoseDueDatePassedThreeDaysAgoIsReported() {
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-26T23:59", 0)))
                .extracting(Found::kind, Found::message)
                .containsExactly(tuple(
                        SuggestionKind.OVERDUE, "Viết CV quá hạn 6 ngày, hạn là 26/12."));
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-29T23:59", 0))).hasSize(1);
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-30T00:00", 0))).isEmpty();
    }

    @Test
    void aSubtaskIsNamedTogetherWithItsParent() {
        DueTask subtask = new DueTask(
                1L, "Buổi 2", "Ôn TOEIC", Priority.MEDIUM, LocalDateTime.parse("2026-12-26T23:59"), 0);

        assertThat(tasks(subtask)).extracting(Found::message)
                .containsExactly("Buổi 2 (thuộc \"Ôn TOEIC\") quá hạn 6 ngày, hạn là 26/12.");
    }

    @Test
    void aTaskMatchingBothRulesIsOnlyReportedAsPostponed() {
        DueTask task = task(1, "Viết CV", Priority.MEDIUM, "2026-12-26T23:59", 3);

        assertThat(tasks(task)).extracting(Found::kind).containsExactly(SuggestionKind.POSTPONED);
        // Tat luat Doi nhieu lan thi viec do van qua han lau.
        assertThat(detect(on(EnumSet.of(SuggestionKind.OVERDUE)), List.of(task), Map.of(), List.of()))
                .extracting(Found::kind).containsExactly(SuggestionKind.OVERDUE);
    }

    @Test
    void highPriorityComesFirstThenTheOlderDueDate() {
        assertThat(tasks(
                task(1, "Thường, cũ", Priority.MEDIUM, "2026-12-01T23:59", 0),
                task(2, "Cao, mới", Priority.HIGH, "2026-12-28T23:59", 0),
                task(3, "Cao, cũ", Priority.HIGH, "2026-12-20T23:59", 0),
                task(4, "Thấp", Priority.LOW, "2026-11-01T23:59", 0)))
                .extracting(Found::taskId).containsExactly(3L, 2L, 1L, 4L);
    }

    // ---- Chon moi sang ----

    @Test
    void theFourRulesComeInAFixedOrder() {
        assertThat(everything(all())).extracting(Found::kind).containsExactly(
                SuggestionKind.CLASH, SuggestionKind.BUSY_DAY, SuggestionKind.POSTPONED, SuggestionKind.OVERDUE);
    }

    @Test
    void eachRuleCanBeTurnedOffAlone() {
        for (SuggestionKind off : SuggestionKind.values()) {
            assertThat(everything(on(EnumSet.complementOf(EnumSet.of(off))))).as("tat %s", off)
                    .extracting(Found::kind).hasSize(3).doesNotContain(off);
        }
    }

    @Test
    void theThresholdsComeFromTheSettings() {
        SuggestionSettings strict = new SuggestionSettings("silent", EnumSet.allOf(SuggestionKind.class), 8, 5, 7);

        assertThat(detect(strict, List.of(
                        task(1, "Dời 4", Priority.MEDIUM, "2027-01-08T23:59", 4),
                        task(2, "Quá 6 ngày", Priority.MEDIUM, "2026-12-26T23:59", 0)),
                Map.of(TODAY, 7), List.of())).isEmpty();
        assertThat(detect(strict, List.of(
                        task(1, "Dời 5", Priority.MEDIUM, "2027-01-08T23:59", 5),
                        task(2, "Quá 7 ngày", Priority.MEDIUM, "2026-12-25T23:59", 0)),
                Map.of(TODAY, 8), List.of())).hasSize(3);
    }

    @Test
    void atMostThreeAreChosenAndTheRestWait() {
        List<Found> found = everything(all());

        assertThat(SuggestionRules.choose(found, List.of(), TODAY)).isEqualTo(found.subList(0, 3));

        // Hom sau, ba cai dau dang nghi thi cai thu tu moi toi luot.
        List<Shown> shown = found.subList(0, 3).stream()
                .map(item -> new Shown(item.situation(), TODAY, false)).toList();
        assertThat(SuggestionRules.choose(found, shown, TODAY.plusDays(1))).containsExactly(found.get(3));
    }

    @Test
    void anUnansweredSuggestionRestsThreeDaysAndAnAnsweredOneSeven() {
        List<Found> found = tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-26T23:59", 0));
        String situation = found.getFirst().situation();

        assertThat(chosenAfter(found, new Shown(situation, TODAY, false), 2)).isEmpty();
        assertThat(chosenAfter(found, new Shown(situation, TODAY, false), 3)).hasSize(1);
        assertThat(chosenAfter(found, new Shown(situation, TODAY, true), 6)).isEmpty();
        assertThat(chosenAfter(found, new Shown(situation, TODAY, true), 7)).hasSize(1);
    }

    /** Tinh huong doi thi tinh lai tu dau (P6): viec doi han, su kien doi gio. Doi luat ma cung viec cung han thi khong. */
    @Test
    void aChangedSituationStartsOverButTheSameOneDoesNot() {
        String task = tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-26T23:59", 0)).getFirst().situation();
        assertThat(tasks(task(1, "Tên mới", Priority.HIGH, "2026-12-26T23:59", 0)).getFirst().situation())
                .as("doi ten, doi uu tien").isEqualTo(task);
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-26T23:59", 3)).getFirst().situation())
                .as("luat khac, cung viec cung han").isEqualTo(task);
        assertThat(tasks(task(1, "Viết CV", Priority.MEDIUM, "2026-12-27T23:59", 0)).getFirst().situation())
                .as("doi han").isNotEqualTo(task);
        assertThat(tasks(task(2, "Viết CV", Priority.MEDIUM, "2026-12-26T23:59", 0)).getFirst().situation())
                .as("viec khac").isNotEqualTo(task);

        TimedEvent meeting = event(1, "Họp nhóm", "2027-01-05T15:00", "2027-01-05T16:30");
        String clash = clashes(meeting, event(2, "Gặp cô", "2027-01-05T16:00", "2027-01-05T17:00"))
                .getFirst().situation();
        assertThat(clashes(meeting, event(2, "Gặp cô", "2027-01-05T16:15", "2027-01-05T17:00")).getFirst().situation())
                .as("doi gio").isNotEqualTo(clash);
        assertThat(clash.length()).as("vua cot situation").isLessThan(200);
    }

    // ---- Ham phu ----

    private static List<Found> chosenAfter(List<Found> found, Shown shown, int days) {
        return SuggestionRules.choose(found, List.of(shown), TODAY.plusDays(days));
    }

    /** Moi luat ra dung mot dieu. */
    private static List<Found> everything(SuggestionSettings settings) {
        return detect(
                settings,
                List.of(
                        task(1, "Quá hạn", Priority.HIGH, "2026-12-26T23:59", 0),
                        task(2, "Dời nhiều", Priority.LOW, "2027-01-08T23:59", 3)),
                Map.of(TODAY, 7),
                List.of(
                        event(1, "Họp nhóm", "2027-01-05T15:00", "2027-01-05T16:30"),
                        event(2, "Gặp cô", "2027-01-05T16:00", "2027-01-05T17:00")));
    }

    private static List<Found> clashes(TimedEvent... events) {
        return detect(all(), List.of(), Map.of(), List.of(events));
    }

    private static List<Found> tasks(DueTask... tasks) {
        return detect(all(), List.of(tasks), Map.of(), List.of());
    }

    private static List<Found> detect(SuggestionSettings settings, List<DueTask> tasks,
            Map<LocalDate, Integer> dueCounts, List<TimedEvent> events) {
        return SuggestionRules.detect(settings, tasks, dueCounts, events, TODAY);
    }

    private static SuggestionSettings all() {
        return on(EnumSet.allOf(SuggestionKind.class));
    }

    private static SuggestionSettings on(Set<SuggestionKind> kinds) {
        return new SuggestionSettings("silent", kinds, 7, 3, 3);
    }

    private static DueTask task(long id, String title, Priority priority, String dueAt, int postponed) {
        return new DueTask(id, title, null, priority, LocalDateTime.parse(dueAt), postponed);
    }

    private static TimedEvent event(long id, String title, String start, String end) {
        return new TimedEvent(id, title, LocalDateTime.parse(start), LocalDateTime.parse(end));
    }
}
