package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.reminder.ReminderRules.AttemptResult;
import dh13c4.minhduc.backend.reminder.ReminderRules.Decision;
import dh13c4.minhduc.backend.reminder.ReminderRules.State;
import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Bang luat gui nhac (SRS R12), lop thuan. Moi trang thai tra ve deu duoc kiem lai cac CHECK cua V6, de CHECK nao bi
 * cham thi lo o day chu khong o luc chay that. Gio viet theo mui gio tai khoan (Asia/Ho_Chi_Minh) cho de doc.
 */
class ReminderRulesTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Duration WINDOW = Duration.ofHours(12);
    private static final Instant NOW = at("2026-12-21T07:00");

    private static Instant at(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(ZONE).toInstant();
    }

    private static State pending() {
        return State.pending();
    }

    private static State retrying(int attempts, Instant nextAttemptAt) {
        return new State(ReminderStatus.PENDING, attempts, nextAttemptAt, null, null);
    }

    private static State failed(int attempts) {
        return new State(ReminderStatus.FAILED, attempts, null, NOW, null);
    }

    /** CHECK cua V6: finished_at rong khi va chi khi PENDING; skip_reason co khi va chi khi SKIPPED; attempts >= 0. */
    private static void assertSatisfiesDatabaseChecks(State state) {
        assertThat(state.attempts()).isNotNegative();
        assertThat(state.status() == ReminderStatus.PENDING).isEqualTo(state.finishedAt() == null);
        assertThat(state.status() == ReminderStatus.SKIPPED).isEqualTo(state.skipReason() != null);
    }

    // ---- Quyet dinh gui, bo qua, cho ----

    static Stream<Arguments> decideCases() {
        Instant remindAt = at("2026-12-21T07:00");
        return Stream.of(
                Arguments.of("chua toi gio thi cho", pending(), remindAt, false, at("2026-12-21T06:59"), Decision.WAIT),
                Arguments.of("dung gio thi gui", pending(), remindAt, false, remindAt, Decision.SEND),
                Arguments.of("tre 12 gio dung bang van gui bu", pending(), remindAt, false, at("2026-12-21T19:00"), Decision.SEND),
                Arguments.of("tre qua 12 gio thi bo qua LATE", pending(), remindAt, false,
                        at("2026-12-21T19:00").plusSeconds(1), Decision.SKIP_LATE),
                Arguments.of("dich da dong thi bo qua TARGET_CLOSED", pending(), remindAt, true, remindAt,
                        Decision.SKIP_TARGET_CLOSED),
                Arguments.of("dich da dong va da tre: van la TARGET_CLOSED (khong hien banner)", pending(), remindAt, true,
                        at("2026-12-23T07:00"), Decision.SKIP_TARGET_CLOSED),
                Arguments.of("dich dong nhung chua toi gio: cho (mo lai truoc gio thi nhac van di)", pending(), remindAt,
                        true, at("2026-12-21T06:00"), Decision.WAIT),
                Arguments.of("dang cho lan thu lai thi cho du remind_at da qua", retrying(1, at("2026-12-21T07:01")),
                        remindAt, false, at("2026-12-21T07:00:30"), Decision.WAIT),
                Arguments.of("toi lan thu lai thi gui", retrying(1, at("2026-12-21T07:01")), remindAt, false,
                        at("2026-12-21T07:01"), Decision.SEND),
                Arguments.of("Gui lai nhac da lo 13 gio: xet tu luc bam nen van gui", retrying(0, at("2026-12-21T20:00")),
                        remindAt, false, at("2026-12-21T20:00"), Decision.SEND),
                Arguments.of("may tat giua cac lan thu lai qua 12 gio thi bo qua LATE", retrying(2, at("2026-12-21T07:05")),
                        remindAt, false, at("2026-12-21T20:00"), Decision.SKIP_LATE));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("decideCases")
    void decide(String description, State state, Instant remindAt, boolean targetClosed, Instant now, Decision expected) {
        assertThat(ReminderRules.decide(state, remindAt, targetClosed, now, WINDOW)).isEqualTo(expected);
    }

    @Test
    void onlyPendingRemindersAreDecided() {
        assertThatThrownBy(() -> ReminderRules.decide(failed(1), NOW, false, NOW, WINDOW))
                .isInstanceOf(IllegalStateException.class);
    }

    // ---- Chu "tre X" ----

    @Test
    void lateNoteStartsAtFiveMinutes() {
        Instant remindAt = at("2026-12-21T07:00");

        assertThat(ReminderRules.lateNote(remindAt, remindAt)).isEmpty();
        assertThat(ReminderRules.lateNote(remindAt, at("2026-12-21T07:04:59"))).isEmpty();
        assertThat(ReminderRules.lateNote(remindAt, at("2026-12-21T07:05"))).contains(Duration.ofMinutes(5));
    }

    @Test
    void lateNoteOfAResentReminderCountsFromTheOriginalTime() {
        // Gui lai luc 20:00 mot nhac 07:00: tin ghi "tre 13 gio", khong phai "tre 0 phut".
        assertThat(ReminderRules.lateNote(at("2026-12-21T07:00"), at("2026-12-21T20:00")))
                .contains(Duration.ofHours(13));
    }

    // ---- Bo qua ----

    @Test
    void skipRecordsTheReasonAndTheTime() {
        for (SkipReason reason : SkipReason.values()) {
            State skipped = ReminderRules.skip(retrying(2, at("2026-12-21T07:05")), reason, NOW);

            assertThat(skipped).isEqualTo(new State(ReminderStatus.SKIPPED, 2, null, NOW, reason));
            assertSatisfiesDatabaseChecks(skipped);
        }
    }

    // ---- Sau mot lan thu ----

    static Stream<Arguments> afterAttemptCases() {
        return Stream.of(
                Arguments.of("gui duoc lan dau", pending(), AttemptResult.DELIVERED, null,
                        new State(ReminderStatus.SENT, 1, null, NOW, null)),
                Arguments.of("gui duoc o lan thu lai", retrying(2, NOW), AttemptResult.DELIVERED, null,
                        new State(ReminderStatus.SENT, 3, null, NOW, null)),
                Arguments.of("loi co dinh thi FAILED ngay", pending(), AttemptResult.PERMANENT_ERROR, null,
                        new State(ReminderStatus.FAILED, 1, null, NOW, null)),
                Arguments.of("loi tam thoi lan 1: thu lai sau 1 phut", pending(), AttemptResult.TRANSIENT_ERROR, null,
                        retrying(1, NOW.plus(Duration.ofMinutes(1)))),
                Arguments.of("loi tam thoi lan 2: thu lai sau 4 phut", retrying(1, NOW), AttemptResult.TRANSIENT_ERROR, null,
                        retrying(2, NOW.plus(Duration.ofMinutes(4)))),
                Arguments.of("loi tam thoi lan 3: thu lai sau 10 phut", retrying(2, NOW), AttemptResult.TRANSIENT_ERROR, null,
                        retrying(3, NOW.plus(Duration.ofMinutes(10)))),
                Arguments.of("loi tam thoi lan 4: het luot, FAILED", retrying(3, NOW), AttemptResult.TRANSIENT_ERROR, null,
                        new State(ReminderStatus.FAILED, 4, null, NOW, null)),
                Arguments.of("loi bat ngo tinh nhu mot lan thu", pending(), AttemptResult.INTERNAL_ERROR, null,
                        retrying(1, NOW.plus(Duration.ofMinutes(1)))),
                Arguments.of("loi bat ngo het luot cung FAILED", retrying(3, NOW), AttemptResult.INTERNAL_ERROR, null,
                        new State(ReminderStatus.FAILED, 4, null, NOW, null)),
                Arguments.of("429 doi lau hon lich: cho dung retry_after", pending(), AttemptResult.TRANSIENT_ERROR,
                        Duration.ofMinutes(3), retrying(1, NOW.plus(Duration.ofMinutes(3)))),
                Arguments.of("429 doi ngan hon lich: van theo lich", pending(), AttemptResult.TRANSIENT_ERROR,
                        Duration.ofSeconds(30), retrying(1, NOW.plus(Duration.ofMinutes(1)))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("afterAttemptCases")
    void afterAttempt(String description, State state, AttemptResult result, Duration retryAfter, State expected) {
        State next = ReminderRules.afterAttempt(state, result, retryAfter, NOW);

        assertThat(next).isEqualTo(expected);
        assertSatisfiesDatabaseChecks(next);
    }

    @Test
    void maxAttemptsIsOneFirstTryPlusThreeRetries() {
        assertThat(ReminderRules.MAX_ATTEMPTS).isEqualTo(4);
    }

    // ---- Gui lai ----

    @Test
    void resendPutsAFailedReminderBackToPendingNow() {
        State next = ReminderRules.resend(failed(4), NOW);

        assertThat(next).isEqualTo(new State(ReminderStatus.PENDING, 0, NOW, null, null));
        assertSatisfiesDatabaseChecks(next);
    }

    @Test
    void onlyFailedRemindersCanBeResent() {
        State sent = new State(ReminderStatus.SENT, 1, null, NOW, null);

        assertThatThrownBy(() -> ReminderRules.resend(sent, NOW))
                .isInstanceOf(WorkTransitionException.class)
                .satisfies(error -> assertThat(((WorkTransitionException) error).code())
                        .isEqualTo(ConflictCode.REMINDER_NOT_FAILED));
        assertThatThrownBy(() -> ReminderRules.resend(pending(), NOW)).isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void bulkResendCoversOnlyTheCatchUpWindow() {
        Instant now = at("2026-12-21T19:00");

        assertThat(ReminderRules.inBulkResendWindow(at("2026-12-21T07:00"), now, WINDOW)).isTrue();
        assertThat(ReminderRules.inBulkResendWindow(at("2026-12-21T07:00").minusSeconds(1), now, WINDOW)).isFalse();
    }

    // ---- Doi han task: theo so ngay, giu gio trong ngay ----

    static Stream<Arguments> taskDueShiftCases() {
        return Stream.of(
                Arguments.of("han 23:59 sua thanh 10:00 cung ngay: nhac 07:00 giu nguyen",
                        "2026-12-21T07:00", "2026-12-21T23:59", "2026-12-21T10:00", "2026-12-21T07:00"),
                Arguments.of("han doi tu 21/12 sang 23/12: nhac sang 07:00 ngay 23/12",
                        "2026-12-21T07:00", "2026-12-21T23:59", "2026-12-23T23:59", "2026-12-23T07:00"),
                Arguments.of("han doi som hon 2 ngay: nhac lui 2 ngay",
                        "2026-12-23T07:00", "2026-12-23T23:59", "2026-12-21T23:59", "2026-12-21T07:00"),
                Arguments.of("nhac 07:00 hom truoc di cung han",
                        "2026-12-20T07:00", "2026-12-21T23:59", "2026-12-22T23:59", "2026-12-21T07:00"),
                // 06:30 va 08:00 ngay 21/12 o Viet Nam la hai ngay UTC khac nhau (20/12 23:30Z va 21/12 01:00Z):
                // ngay phai tinh theo mui gio tai khoan nen khong doi.
                Arguments.of("cung ngay theo gio Viet Nam du khac ngay UTC: khong doi",
                        "2026-12-21T06:00", "2026-12-21T06:30", "2026-12-21T08:00", "2026-12-21T06:00"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("taskDueShiftCases")
    void shiftForTaskDue(String description, String remindAt, String oldDue, String newDue, String expected) {
        assertThat(ReminderRules.shiftForTaskDue(at(remindAt), at(oldDue), at(newDue), ZONE)).isEqualTo(at(expected));
    }

    @Test
    void settingOrRemovingTheDueDateDoesNotMoveReminders() {
        Instant remindAt = at("2026-12-21T07:00");

        assertThat(ReminderRules.shiftForTaskDue(remindAt, null, at("2026-12-25T23:59"), ZONE)).isEqualTo(remindAt);
        assertThat(ReminderRules.shiftForTaskDue(remindAt, at("2026-12-21T23:59"), null, ZONE)).isEqualTo(remindAt);
    }

    // ---- Nhac tu dong truoc han (NOW la 07:00 ngay 21/12) ----

    static Stream<Arguments> autoRemindAtCases() {
        return Stream.of(
                Arguments.of("han 23:59: nhac luc 22:59", "2026-12-21T23:59", "2026-12-21T22:59"),
                Arguments.of("han 00:30: nhac luc 23:30 hom truoc", "2026-12-22T00:30", "2026-12-21T23:30"),
                Arguments.of("con 61 phut toi han: van tao", "2026-12-21T08:01", "2026-12-21T07:01"),
                Arguments.of("con dung 60 phut: gio nhac la bay gio, khong tao", "2026-12-21T08:00", null),
                Arguments.of("con duoi 60 phut: khong tao", "2026-12-21T07:59", null),
                Arguments.of("han da qua: khong tao", "2026-12-20T23:59", null));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("autoRemindAtCases")
    void autoRemindAt(String description, String dueAt, String expected) {
        assertThat(ReminderRules.autoRemindAt(at(dueAt), NOW))
                .isEqualTo(Optional.ofNullable(expected).map(ReminderRulesTest::at));
    }

    @Test
    void aTaskWithoutADueDateHasNoAutoReminder() {
        assertThat(ReminderRules.autoRemindAt(null, NOW)).isEmpty();
    }

    // ---- Doi gio su kien ----

    static Stream<Arguments> eventShiftCases() {
        return Stream.of(
                Arguments.of("co gio sang co gio: 05:00 thanh 06:00, nhac 04:45 thanh 05:45",
                        "2026-12-21T04:45", "2026-12-21T05:00", false, "2026-12-21T06:00", false, "2026-12-21T05:45"),
                Arguments.of("co gio qua nua dem: 23:30 thanh 00:30 hom sau, nhac di theo dung do lech",
                        "2026-12-21T23:15", "2026-12-21T23:30", false, "2026-12-22T00:30", false, "2026-12-22T00:15"),
                Arguments.of("ca ngay doi sang hom sau: nhac 07:00 ngay dien ra di theo ngay",
                        "2026-12-25T07:00", "2026-12-25T00:00", true, "2026-12-26T00:00", true, "2026-12-26T07:00"),
                Arguments.of("ca ngay thanh co gio 05:00 cung ngay: nhac 07:00 giu nguyen (khong thanh 12:00)",
                        "2026-12-25T07:00", "2026-12-25T00:00", true, "2026-12-25T05:00", false, "2026-12-25T07:00"),
                Arguments.of("co gio thanh ca ngay hom sau: nhac sang hom sau, giu gio",
                        "2026-12-21T04:45", "2026-12-21T05:00", false, "2026-12-22T00:00", true, "2026-12-22T04:45"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("eventShiftCases")
    void shiftForEvent(String description, String remindAt, String oldStart, boolean oldAllDay, String newStart,
            boolean newAllDay, String expected) {
        assertThat(ReminderRules.shiftForEvent(at(remindAt), at(oldStart), oldAllDay, at(newStart), newAllDay, ZONE))
                .isEqualTo(at(expected));
    }
}
