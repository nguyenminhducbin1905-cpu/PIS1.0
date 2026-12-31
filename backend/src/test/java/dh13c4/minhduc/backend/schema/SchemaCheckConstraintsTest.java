package dh13c4.minhduc.backend.schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dac ta chay duoc cua cac rang buoc CHECK va UNIQUE trong DB (V1 den V13). Ghi thang bang SQL, KHONG qua service:
 * day la luoi an toan cuoi cung, phai dung duoc ca khi Java co loi. Moi ca sai kiem ma loi PostgreSQL (23514 CHECK,
 * 23505 UNIQUE) VA ten rang buoc, de chac dung rang buoc do da chan. Chay tren pis_test, rollback sau moi ca.
 *
 * <p>Luu y PostgreSQL: sau mot cau loi, transaction bi huy; nen moi ca loi la cau cuoi cua mot lan chay rieng.
 */
@SpringBootTest
@Transactional
class SchemaCheckConstraintsTest {

    private static final String CHECK_VIOLATION = "23514";
    private static final String UNIQUE_VIOLATION = "23505";

    /** Moi CHECK cua schema core va ai phai co dac ta o day; them CHECK moi ma quen dac ta thi ca kiem danh muc se do. */
    private static final Set<String> SPECIFIED_CHECKS = Set.of(
            "ck_goal_status", "ck_goal_dates", "ck_goal_completed_at",
            "ck_project_status", "ck_project_dates", "ck_project_completed_at",
            "ck_task_status", "ck_task_priority", "ck_task_progress", "ck_task_done_progress",
            "ck_task_todo_progress", "ck_task_not_self_parent", "ck_task_not_self_blocked", "ck_task_minutes",
            "ck_task_completed_at", "ck_task_cancelled_at", "ck_task_full_progress",
            "ck_event_time", "ck_event_all_day_length",
            "ck_reminder_target", "ck_reminder_status",
            "ck_reminder_attempts", "ck_reminder_finished_at", "ck_reminder_skip_reason", "ck_reminder_skipped",
            "ck_reminder_minutes_before_due",
            "ck_notification_status", "ck_notification_type",
            "ck_reschedule_source", "ck_reschedule_changed",
            "ck_ai_log_outcome", "ck_memory_source", "ck_embedding_source",
            "ck_claude_request_status", "ck_claude_request_failure", "ck_claude_request_sent",
            "ck_claude_request_finished", "ck_claude_request_failed",
            "ck_suggestion_kind", "ck_suggestion_mode", "ck_suggestion_answer", "ck_suggestion_answered",
            "ck_suggestion_target");

    private static final Set<String> SPECIFIED_UNIQUES = Set.of(
            "app_user_username_key", "app_user_telegram_chat_id_key", "tag_name_key",
            "uq_embedding_task", "uq_embedding_event", "uq_embedding_memory", "uq_suggestion_situation_day");

    /** Chi muc duy nhat co dieu kien (WHERE): khong nam trong pg_constraint nen danh muc doc rieng. */
    private static final Set<String> SPECIFIED_UNIQUE_INDEXES = Set.of("uq_reminder_before_due_task");

    private static final String T1 = "'2031-03-20 09:00:00+00'";
    private static final String T2 = "'2031-03-20 10:00:00+00'";

    @Autowired
    private JdbcTemplate jdbc;

    // ---- Danh muc: khong co rang buoc nao nam ngoai dac ta ----

    @Test
    void everyCheckAndUniqueConstraintOfTheSchemaIsSpecifiedHere() {
        List<String> checks = constraintNames("c");
        List<String> uniques = constraintNames("u");

        assertThat(checks).containsExactlyInAnyOrderElementsOf(SPECIFIED_CHECKS);
        assertThat(uniques).containsExactlyInAnyOrderElementsOf(SPECIFIED_UNIQUES);
        assertThat(standaloneUniqueIndexNames()).containsExactlyInAnyOrderElementsOf(SPECIFIED_UNIQUE_INDEXES);
    }

    // ---- CHECK tren mot dong (khong can dong khac) ----

    static Stream<Arguments> singleRowViolations() {
        return Stream.of(
                // goal. Trang thai la vi pham CA ck_goal_status lan ck_goal_completed_at (CHECK nay chi nhan ba trang
                // thai hop le); PostgreSQL kiem CHECK theo thu tu ten va chi bao cai dau tien, nen chap nhan ca hai ten.
                Arguments.of("goal: trang thai la", "ck_goal_status|ck_goal_completed_at",
                        "insert into core.goal (name, status) values ('zz-test', 'DONE')"),
                Arguments.of("goal: han truoc ngay bat dau", "ck_goal_dates",
                        "insert into core.goal (name, start_date, due_date) values ('zz-test', '2031-01-10', '2031-01-09')"),
                Arguments.of("goal: COMPLETED ma thieu completed_at", "ck_goal_completed_at",
                        "insert into core.goal (name, status) values ('zz-test', 'COMPLETED')"),
                Arguments.of("goal: ACTIVE ma co completed_at", "ck_goal_completed_at",
                        "insert into core.goal (name, completed_at) values ('zz-test', " + T1 + ")"),
                // project (trang thai la: cung ly do nhu goal)
                Arguments.of("project: trang thai la", "ck_project_status|ck_project_completed_at",
                        "insert into core.project (name, status) values ('zz-test', 'DONE')"),
                Arguments.of("project: han truoc ngay bat dau", "ck_project_dates",
                        "insert into core.project (name, start_date, due_date) values ('zz-test', '2031-01-10', '2031-01-09')"),
                Arguments.of("project: COMPLETED ma thieu completed_at", "ck_project_completed_at",
                        "insert into core.project (name, status) values ('zz-test', 'COMPLETED')"),
                Arguments.of("project: ACTIVE ma co completed_at", "ck_project_completed_at",
                        "insert into core.project (name, completed_at) values ('zz-test', " + T1 + ")"),
                // task (V1)
                Arguments.of("task: trang thai la", "ck_task_status",
                        "insert into core.task (title, status) values ('zz-test', 'BLOCKED')"),
                Arguments.of("task: uu tien ngoai 1, 2, 3", "ck_task_priority",
                        "insert into core.task (title, priority) values ('zz-test', 4)"),
                Arguments.of("task: tien do am", "ck_task_progress",
                        "insert into core.task (title, status, progress) values ('zz-test', 'IN_PROGRESS', -1)"),
                Arguments.of("task: DONE ma tien do khac 100", "ck_task_done_progress",
                        "insert into core.task (title, status, progress, completed_at) values ('zz-test', 'DONE', 50, " + T1 + ")"),
                Arguments.of("task: TODO ma tien do khac 0", "ck_task_todo_progress",
                        "insert into core.task (title, status, progress) values ('zz-test', 'TODO', 30)"),
                Arguments.of("task: so phut uoc tinh am", "ck_task_minutes",
                        "insert into core.task (title, estimated_minutes) values ('zz-test', -1)"),
                Arguments.of("task: so phut thuc te am", "ck_task_minutes",
                        "insert into core.task (title, actual_minutes) values ('zz-test', -1)"),
                // task (V2)
                Arguments.of("task: DONE ma thieu completed_at", "ck_task_completed_at",
                        "insert into core.task (title, status, progress) values ('zz-test', 'DONE', 100)"),
                Arguments.of("task: chua DONE ma co completed_at", "ck_task_completed_at",
                        "insert into core.task (title, status, progress, completed_at) values ('zz-test', 'IN_PROGRESS', 10, " + T1 + ")"),
                Arguments.of("task: CANCELLED ma thieu cancelled_at", "ck_task_cancelled_at",
                        "insert into core.task (title, status, progress) values ('zz-test', 'CANCELLED', 10)"),
                Arguments.of("task: chua huy ma co cancelled_at", "ck_task_cancelled_at",
                        "insert into core.task (title, cancelled_at) values ('zz-test', " + T1 + ")"),
                Arguments.of("task: 100% ma chua DONE", "ck_task_full_progress",
                        "insert into core.task (title, status, progress) values ('zz-test', 'IN_PROGRESS', 100)"),
                // calendar_event (V1, V5)
                Arguments.of("su kien: ket thuc truoc bat dau", "ck_event_time",
                        "insert into core.calendar_event (title, start_at, end_at) values ('zz-test', " + T2 + ", " + T1 + ")"),
                Arguments.of("su kien ca ngay: dai 0 phut", "ck_event_all_day_length",
                        "insert into core.calendar_event (title, start_at, end_at, is_all_day) values ('zz-test', " + T1 + ", " + T1 + ", true)"),
                // reminder, notification_log
                Arguments.of("nhac viec: khong gan task cung khong gan su kien", "ck_reminder_target",
                        "insert into core.reminder (remind_at) values (" + T1 + ")"),
                Arguments.of("nhat ky gui: trang thai la", "ck_notification_status",
                        "insert into core.notification_log (message, status) values ('zz-test', 'PENDING')"),
                Arguments.of("nhat ky gui: loai tin la", "ck_notification_type",
                        "insert into core.notification_log (message, status, \"type\") values ('zz-test', 'SENT', 'WEEKLY')"),
                // ai_log (V9)
                Arguments.of("nhat ky hoi AI: ket cuc la", "ck_ai_log_outcome",
                        "insert into ai.ai_log (asked_at, outcome, model_calls, tokens_in, tokens_out, duration_ms)"
                                + " values (now(), 'BUSY', 0, 0, 0, 0)"),
                // memory, embedding (V10)
                Arguments.of("Memory: nguon la", "ck_memory_source",
                        "insert into ai.memory (content, source, created_at, updated_at) values ('zz-test', 'AI', now(), now())"),
                Arguments.of("vector: khong thuoc nguon nao", "ck_embedding_source",
                        "insert into ai.embedding (content_hash, embedding) values ('zz', array_fill(0, array[1024])::vector)"),
                // claude_request (V11)
                Arguments.of("hoi Claude: trang thai la", "ck_claude_request_status",
                        claudeRequest("'WAITING', null, now(), null")),
                Arguments.of("hoi Claude: ly do hong la", "ck_claude_request_failure",
                        claudeRequest("'FAILED', 'UNKNOWN', now(), now()")),
                Arguments.of("hoi Claude: da gui ma khong co luc gui", "ck_claude_request_sent",
                        claudeRequest("'SENDING', null, null, null")),
                Arguments.of("hoi Claude: ban nhap ma co luc gui", "ck_claude_request_sent",
                        claudeRequest("'DRAFT', null, now(), null")),
                Arguments.of("hoi Claude: xong ma khong co luc xong", "ck_claude_request_finished",
                        claudeRequest("'DONE', null, now(), null")),
                Arguments.of("hoi Claude: dang gui ma co luc xong", "ck_claude_request_finished",
                        claudeRequest("'SENDING', null, now(), now()")),
                Arguments.of("hoi Claude: hong ma khong co ly do", "ck_claude_request_failed",
                        claudeRequest("'FAILED', null, now(), now()")),
                Arguments.of("hoi Claude: xong ma co ly do hong", "ck_claude_request_failed",
                        claudeRequest("'DONE', 'BUSY', now(), now()")),
                // suggestion (V13)
                Arguments.of("de xuat: luat la", "ck_suggestion_kind",
                        suggestion("'LATE', 'SILENT', null, null, null, null, null")),
                Arguments.of("de xuat: che do la", "ck_suggestion_mode",
                        suggestion("'BUSY_DAY', 'OFF', null, null, null, null, null")),
                Arguments.of("de xuat: nut la", "ck_suggestion_answer",
                        suggestion("'BUSY_DAY', 'SILENT', null, null, null, 'DONE', now()")),
                Arguments.of("de xuat: da bam ma khong co luc bam", "ck_suggestion_answered",
                        suggestion("'BUSY_DAY', 'SILENT', null, null, null, 'USEFUL', null")),
                Arguments.of("de xuat: chua bam ma co luc bam", "ck_suggestion_answered",
                        suggestion("'BUSY_DAY', 'SILENT', null, null, null, null, now()")),
                Arguments.of("de xuat: qua han ma khong co viec", "ck_suggestion_target",
                        suggestion("'OVERDUE', 'SILENT', null, null, null, null, null")),
                Arguments.of("de xuat: don viec ma gan mot viec", "ck_suggestion_target",
                        suggestion("'BUSY_DAY', 'SILENT', 1, null, null, null, null")),
                Arguments.of("de xuat: trung gio ma chi co mot su kien", "ck_suggestion_target",
                        suggestion("'CLASH', 'SILENT', null, 1, null, null, null")));
    }

    /** values: status, failure, sent_at, finished_at. */
    private static String claudeRequest(String values) {
        return "insert into ai.claude_request (question, context, created_at, status, failure, sent_at, finished_at)"
                + " values ('zz-test', 'zz-test', now(), " + values + ")";
    }

    /** values: kind, mode, task_id, event_id, other_event_id, answer, answered_at. */
    private static String suggestion(String values) {
        return "insert into core.suggestion (situation, suggested_on, message, kind, mode, task_id, event_id,"
                + " other_event_id, answer, answered_at) values ('zz-test', '2031-03-20', 'zz-test', " + values + ")";
    }

    /** constraints: mot ten, hoac nhieu ten cach nhau boi | khi dong sai vi pham nhieu CHECK cung luc. */
    @ParameterizedTest(name = "{0}")
    @MethodSource("singleRowViolations")
    void aSingleRowViolationIsRejectedByTheNamedCheck(String description, String constraints, String sql) {
        assertViolates(CHECK_VIOLATION, Set.of(constraints.split("\\|")), () -> jdbc.update(sql));
    }

    // ---- CHECK can dong khac (task, su kien da co) ----

    @Test
    void aTaskCannotBeItsOwnParent() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_task_not_self_parent",
                () -> jdbc.update("update core.task set parent_task_id = task_id where task_id = ?", task));
    }

    @Test
    void aTaskCannotBlockItself() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_task_not_self_blocked",
                () -> jdbc.update("update core.task set blocked_by_task_id = task_id where task_id = ?", task));
    }

    @Test
    void aReminderCannotTargetBothATaskAndAnEvent() {
        long task = insertTask();
        long event = insertEvent();

        assertViolates(CHECK_VIOLATION, "ck_reminder_target",
                () -> jdbc.update("insert into core.reminder (task_id, event_id, remind_at) values (?, ?, " + T1 + ")",
                        task, event));
    }

    @Test
    void aVectorBelongsToExactlyOneSource() {
        long task = insertTask();
        long event = insertEvent();

        assertViolates(CHECK_VIOLATION, "ck_embedding_source",
                () -> jdbc.update("insert into ai.embedding (task_id, event_id, content_hash, embedding)"
                        + " values (?, ?, 'zz', array_fill(0, array[1024])::vector)", task, event));
    }

    /** Trang thai la (V6 da them SKIPPED vao danh sach). Co finished_at de chi vi pham dung ck_reminder_status. */
    @Test
    void aReminderStatusOutsideTheListIsRejected() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_status",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, status, finished_at) values (?, "
                        + T1 + ", 'DONE', " + T1 + ")", task));
    }

    // ---- reminder (V6): moi ca chi vi pham dung mot CHECK (co task de khong cham ck_reminder_target) ----

    @Test
    void reminderAttemptsCannotBeNegative() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_attempts",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, attempts) values (?, " + T1 + ", -1)",
                        task));
    }

    @Test
    void aPendingReminderHasNoFinishedAt() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_finished_at",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, finished_at) values (?, " + T1 + ", "
                        + T1 + ")", task));
    }

    @Test
    void aFinishedReminderHasAFinishedAt() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_finished_at",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, status) values (?, " + T1 + ", 'SENT')",
                        task));
    }

    @Test
    void aSkipReasonOutsideTheListIsRejected() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_skip_reason",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, status, finished_at, skip_reason) "
                        + "values (?, " + T1 + ", 'SKIPPED', " + T1 + ", 'OTHER')", task));
    }

    @Test
    void aSkippedReminderHasASkipReason() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_skipped",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, status, finished_at) values (?, "
                        + T1 + ", 'SKIPPED', " + T1 + ")", task));
    }

    @Test
    void onlyASkippedReminderHasASkipReason() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_skipped",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, status, finished_at, skip_reason) "
                        + "values (?, " + T1 + ", 'SENT', " + T1 + ", 'LATE')", task));
    }

    // ---- reminder (V7): nhac tu dong truoc han ----

    @Test
    void anAutoReminderIsAtLeastOneMinuteBeforeTheDueDate() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reminder_minutes_before_due",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, minutes_before_due) values (?, " + T1
                        + ", 0)", task));
    }

    @Test
    void anEventHasNoAutoReminder() {
        long event = insertEvent();

        assertViolates(CHECK_VIOLATION, "ck_reminder_minutes_before_due",
                () -> jdbc.update("insert into core.reminder (event_id, remind_at, minutes_before_due) values (?, " + T1
                        + ", 60)", event));
    }

    @Test
    void aTaskHasAtMostOneAutoReminder() {
        long task = insertTask();
        jdbc.update("insert into core.reminder (task_id, remind_at, minutes_before_due) values (?, " + T1 + ", 60)", task);

        assertViolates(UNIQUE_VIOLATION, "uq_reminder_before_due_task",
                () -> jdbc.update("insert into core.reminder (task_id, remind_at, minutes_before_due) values (?, " + T2
                        + ", 60)", task));
    }

    @Test
    void aRescheduleSourceOutsideTheListIsRejected() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reschedule_source",
                () -> jdbc.update("insert into core.task_reschedule_history (task_id, new_due_at, source) values (?, "
                        + T1 + ", 'SYSTEM')", task));
    }

    @Test
    void aRescheduleWithBothDatesEmptyIsRejected() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reschedule_changed",
                () -> jdbc.update("insert into core.task_reschedule_history (task_id) values (?)", task));
    }

    @Test
    void aRescheduleWithTheSameDateIsRejected() {
        long task = insertTask();

        assertViolates(CHECK_VIOLATION, "ck_reschedule_changed",
                () -> jdbc.update("insert into core.task_reschedule_history (task_id, old_due_at, new_due_at) values (?, "
                        + T1 + ", " + T1 + ")", task));
    }

    // ---- UNIQUE ----

    @Test
    void usernamesAreUnique() {
        jdbc.update("insert into core.app_user (username, password_hash) values ('zz-test-user', 'x')");

        assertViolates(UNIQUE_VIOLATION, "app_user_username_key",
                () -> jdbc.update("insert into core.app_user (username, password_hash) values ('zz-test-user', 'y')"));
    }

    @Test
    void telegramChatIdsAreUniqueButMayBeEmptyForManyUsers() {
        // Nhieu dong de trong chat id la hop le (UNIQUE bo qua NULL).
        jdbc.update("insert into core.app_user (username, password_hash) values ('zz-test-1', 'x')");
        jdbc.update("insert into core.app_user (username, password_hash) values ('zz-test-2', 'x')");
        jdbc.update("insert into core.app_user (username, password_hash, telegram_chat_id) values ('zz-test-3', 'x', 'zz-chat')");

        assertViolates(UNIQUE_VIOLATION, "app_user_telegram_chat_id_key",
                () -> jdbc.update("insert into core.app_user (username, password_hash, telegram_chat_id) "
                        + "values ('zz-test-4', 'x', 'zz-chat')"));
    }

    @Test
    void tagNamesAreUnique() {
        jdbc.update("insert into core.tag (name) values ('zz-test-tag')");

        assertViolates(UNIQUE_VIOLATION, "tag_name_key",
                () -> jdbc.update("insert into core.tag (name) values ('zz-test-tag')"));
    }

    /** Hien trang (muc Viec de sau): ten Tag phan biet hoa thuong, nen hai ten chi khac hoa thuong cung ton tai. */
    /** Mot tinh huong moi ngay neu mot lan (SRS P3, P6); ngay khac thi duoc. */
    @Test
    void aSituationIsSuggestedAtMostOncePerDay() {
        String busyDay = suggestion("'BUSY_DAY', 'SILENT', null, null, null, null, null");
        jdbc.update(busyDay);
        jdbc.update(busyDay.replace("2031-03-20", "2031-03-21"));

        assertViolates(UNIQUE_VIOLATION, "uq_suggestion_situation_day", () -> jdbc.update(busyDay));
    }

    @Test
    void tagNamesDifferingOnlyInCaseAreCurrentlyBothAllowed() {
        assertThatCode(() -> {
            jdbc.update("insert into core.tag (name) values ('zz-test-hoc')");
            jdbc.update("insert into core.tag (name) values ('ZZ-TEST-HOC')");
        }).doesNotThrowAnyException();
    }

    // ---- Dong hop le: CHECK khong chan nham ----

    @Test
    void validRowsAtTheEdgesAreAccepted() {
        long task = insertTask();
        long event = insertEvent();

        assertThatCode(() -> {
            // Goal, Project: COMPLETED co moc; ARCHIVED co hoac khong co moc; han trung ngay bat dau.
            for (String table : List.of("goal", "project")) {
                jdbc.update("insert into core." + table + " (name, status, completed_at) values ('zz-test', 'COMPLETED', " + T1 + ")");
                jdbc.update("insert into core." + table + " (name, status) values ('zz-test', 'ARCHIVED')");
                jdbc.update("insert into core." + table + " (name, status, completed_at) values ('zz-test', 'ARCHIVED', " + T1 + ")");
                jdbc.update("insert into core." + table + " (name, start_date, due_date) values ('zz-test', '2031-01-10', '2031-01-10')");
            }
            // Task: DONE 100 co moc; CANCELLED giu tien do do dang; IN_PROGRESS 0 va 99; so phut 0.
            jdbc.update("insert into core.task (title, status, progress, completed_at) values ('zz-test', 'DONE', 100, " + T1 + ")");
            jdbc.update("insert into core.task (title, status, progress, cancelled_at) values ('zz-test', 'CANCELLED', 40, " + T1 + ")");
            jdbc.update("insert into core.task (title, status, progress) values ('zz-test', 'IN_PROGRESS', 0)");
            jdbc.update("insert into core.task (title, status, progress) values ('zz-test', 'IN_PROGRESS', 99)");
            jdbc.update("insert into core.task (title, estimated_minutes, actual_minutes) values ('zz-test', 0, 0)");
            // Su kien: co gio dai 0 phut; ca ngay dung mot ngay.
            jdbc.update("insert into core.calendar_event (title, start_at, end_at) values ('zz-test', " + T1 + ", " + T1 + ")");
            jdbc.update("insert into core.calendar_event (title, start_at, end_at, is_all_day) "
                    + "values ('zz-test', '2031-03-19 17:00:00+00', '2031-03-20 17:00:00+00', true)");
            // Nhac viec cho task hoac su kien, du bon trang thai (V6): PENDING moi va dang cho thu lai; SENT, FAILED
            // co finished_at; SKIPPED co finished_at va mot trong hai ly do. Nhat ky gui SENT, FAILED, SKIPPED.
            jdbc.update("insert into core.reminder (task_id, remind_at, status) values (?, " + T1 + ", 'PENDING')", task);
            jdbc.update("insert into core.reminder (task_id, remind_at, attempts, next_attempt_at) values (?, " + T1
                    + ", 2, " + T2 + ")", task);
            jdbc.update("insert into core.reminder (event_id, remind_at, status, attempts, finished_at) values (?, " + T1
                    + ", 'SENT', 1, " + T1 + ")", event);
            jdbc.update("insert into core.reminder (task_id, remind_at, status, attempts, finished_at) values (?, " + T1
                    + ", 'FAILED', 4, " + T2 + ")", task);
            jdbc.update("insert into core.reminder (task_id, remind_at, status, finished_at, skip_reason) values (?, " + T1
                    + ", 'SKIPPED', " + T2 + ", 'LATE')", task);
            jdbc.update("insert into core.reminder (event_id, remind_at, status, finished_at, skip_reason) values (?, " + T1
                    + ", 'SKIPPED', " + T2 + ", 'TARGET_CLOSED')", event);
            // Nhac tu dong truoc han (V7) cung cac nhac thuong o tren cua cung task; task khac cung co nhac tu dong rieng.
            jdbc.update("insert into core.reminder (task_id, remind_at, minutes_before_due) values (?, " + T1 + ", 60)", task);
            jdbc.update("insert into core.reminder (task_id, remind_at, minutes_before_due) values (?, " + T1 + ", 60)",
                    insertTask());
            jdbc.update("insert into core.notification_log (message, status) values ('zz-test', 'SENT')");
            jdbc.update("insert into core.notification_log (message, status) values ('zz-test', 'FAILED')");
            jdbc.update("insert into core.notification_log (message, status) values ('zz-test', 'SKIPPED')");
            jdbc.update("insert into core.notification_log (message, status, \"type\") values ('zz-test', 'SENT', 'DAILY_BRIEF')");
            // Lich su doi han: dat han lan dau (USER), bo han (AI).
            jdbc.update("insert into core.task_reschedule_history (task_id, new_due_at, source) values (?, " + T1 + ", 'USER')", task);
            jdbc.update("insert into core.task_reschedule_history (task_id, old_due_at, source) values (?, " + T1 + ", 'AI')", task);
            // Hoi Claude: ban nhap, dang gui, xong, hong.
            jdbc.update(claudeRequest("'DRAFT', null, null, null"));
            jdbc.update(claudeRequest("'SENDING', null, now(), null"));
            jdbc.update(claudeRequest("'DONE', null, now(), now()"));
            jdbc.update(claudeRequest("'FAILED', 'LOST', now(), now()"));
            // De xuat: chua bam, da bam; moi loai dung dich cua no.
            jdbc.update(suggestion("'BUSY_DAY', 'SILENT', null, null, null, null, null")
                    .replace("zz-test", "zz-test-1"));
            jdbc.update(suggestion("'OVERDUE', 'SILENT', " + task + ", null, null, 'USEFUL', now()")
                    .replace("zz-test", "zz-test-2"));
            jdbc.update(suggestion("'CLASH', 'ON', null, " + event + ", " + event + ", 'DISMISSED', now()")
                    .replace("zz-test", "zz-test-3"));
        }).doesNotThrowAnyException();
    }

    // ---- Ham phu ----

    private long insertTask() {
        return jdbc.queryForObject("insert into core.task (title) values ('zz-test-task') returning task_id", Long.class);
    }

    private long insertEvent() {
        return jdbc.queryForObject("insert into core.calendar_event (title, start_at, end_at) values ('zz-test-event', "
                + T1 + ", " + T2 + ") returning event_id", Long.class);
    }

    /** contype: 'c' la CHECK, 'u' la UNIQUE; chi lay schema core. */
    private List<String> constraintNames(String type) {
        return jdbc.queryForList("""
                select c.conname
                from pg_constraint c
                join pg_namespace n on n.oid = c.connamespace
                where n.nspname in ('core', 'ai') and c.contype = ?
                """, String.class, type);
    }

    /** Chi muc duy nhat cua schema core va ai khong thuoc rang buoc nao (khoa chinh, UNIQUE deu co dong trong pg_constraint). */
    private List<String> standaloneUniqueIndexNames() {
        return jdbc.queryForList("""
                select c.relname
                from pg_index i
                join pg_class c on c.oid = i.indexrelid
                join pg_namespace n on n.oid = c.relnamespace
                where n.nspname in ('core', 'ai') and i.indisunique
                  and not exists (select 1 from pg_constraint k where k.conindid = i.indexrelid)
                """, String.class);
    }

    /** Cau lenh phai bi DB tu choi voi dung ma loi PostgreSQL va dung ten rang buoc. */
    private static void assertViolates(String sqlState, String constraint, ThrowingCallable statement) {
        assertViolates(sqlState, Set.of(constraint), statement);
    }

    /** Nhu tren, nhung chap nhan mot trong cac ten (dong sai vi pham nhieu CHECK, PostgreSQL bao cai dau tien). */
    private static void assertViolates(String sqlState, Set<String> constraints, ThrowingCallable statement) {
        assertThatThrownBy(statement)
                .isInstanceOf(DataIntegrityViolationException.class)
                .satisfies(error -> {
                    Throwable cause = ((DataIntegrityViolationException) error).getMostSpecificCause();
                    assertThat(cause).isInstanceOf(SQLException.class);
                    assertThat(((SQLException) cause).getSQLState()).isEqualTo(sqlState);
                    assertThat(constraints).anyMatch(name -> cause.getMessage().contains("\"" + name + "\""));
                });
    }
}
