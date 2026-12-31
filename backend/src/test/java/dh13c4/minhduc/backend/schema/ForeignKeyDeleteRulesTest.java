package dh13c4.minhduc.backend.schema;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dac ta chay duoc cua 18 quy tac xoa khoa ngoai (SRS A3, V1, V10, V13). Ghi va xoa thang bang SQL, KHONG qua service:
 * day la hanh vi cua chinh DB, phai dung ca khi Java co loi hoac khi xoa bang tay. Chay tren pis_test, rollback.
 */
@SpringBootTest
@Transactional
class ForeignKeyDeleteRulesTest {

    /** confdeltype cua PostgreSQL: c = CASCADE, n = SET NULL. */
    private static final String CASCADE = "c";
    private static final String SET_NULL = "n";

    /** Moi khoa ngoai cua schema core va ai, kem quy tac xoa da chot; them hay doi khoa ngoai ma quen dac ta thi ca danh muc do. */
    private static final Map<String, String> SPECIFIED_DELETE_RULES = Map.ofEntries(
            Map.entry("fk_project_goal", SET_NULL),
            Map.entry("fk_task_project", SET_NULL),
            Map.entry("fk_task_parent", CASCADE),
            Map.entry("fk_task_blocked_by", SET_NULL),
            Map.entry("fk_tasktag_task", CASCADE),
            Map.entry("fk_tasktag_tag", CASCADE),
            Map.entry("fk_event_project", SET_NULL),
            Map.entry("fk_event_task", SET_NULL),
            Map.entry("fk_reminder_task", CASCADE),
            Map.entry("fk_reminder_event", CASCADE),
            Map.entry("fk_notification_reminder", SET_NULL),
            Map.entry("fk_reschedule_task", CASCADE),
            Map.entry("fk_embedding_task", CASCADE),
            Map.entry("fk_embedding_event", CASCADE),
            Map.entry("fk_embedding_memory", CASCADE),
            Map.entry("fk_suggestion_task", CASCADE),
            Map.entry("fk_suggestion_event", CASCADE),
            Map.entry("fk_suggestion_other_event", CASCADE));

    private static final String T1 = "'2031-03-20 09:00:00+00'";
    private static final String T2 = "'2031-03-20 10:00:00+00'";

    @Autowired
    private JdbcTemplate jdbc;

    // ---- Danh muc ----

    @Test
    void everyForeignKeyOfTheSchemaHasTheSpecifiedDeleteRule() {
        Map<String, String> actual = jdbc.queryForList("""
                        select c.conname, c.confdeltype::text as rule
                        from pg_constraint c
                        join pg_namespace n on n.oid = c.connamespace
                        where n.nspname in ('core', 'ai') and c.contype = 'f'
                        """).stream()
                .collect(Collectors.toMap(row -> (String) row.get("conname"), row -> (String) row.get("rule")));

        assertThat(actual).containsExactlyInAnyOrderEntriesOf(SPECIFIED_DELETE_RULES);
    }

    // ---- SET NULL: dong con con lai, chi mat lien ket ----

    @Test
    void deletingAGoalDetachesItsProjects() {
        long goal = insertGoal();
        long project = insertProject(goal);

        delete("goal", "goal_id", goal);

        assertThat(exists("project", "project_id", project)).isTrue();
        assertThat(longColumn("project", "goal_id", "project_id", project)).isNull();
    }

    @Test
    void deletingAProjectMovesItsTasksToTheInbox() {
        long project = insertProject(null);
        long task = insertTask(project);

        delete("project", "project_id", project);

        assertThat(exists("task", "task_id", task)).isTrue();
        assertThat(longColumn("task", "project_id", "task_id", task)).isNull();
    }

    @Test
    void deletingAProjectKeepsItsEventsWithoutTheLink() {
        long project = insertProject(null);
        long event = insertEvent(project, null);

        delete("project", "project_id", project);

        assertThat(exists("calendar_event", "event_id", event)).isTrue();
        assertThat(longColumn("calendar_event", "project_id", "event_id", event)).isNull();
    }

    @Test
    void deletingATaskUnblocksTheTasksWaitingForIt() {
        long blocker = insertTask(null);
        long waiting = insertTask(null);
        jdbc.update("update core.task set blocked_by_task_id = ? where task_id = ?", blocker, waiting);

        delete("task", "task_id", blocker);

        assertThat(exists("task", "task_id", waiting)).isTrue();
        assertThat(longColumn("task", "blocked_by_task_id", "task_id", waiting)).isNull();
    }

    @Test
    void deletingATaskKeepsItsEventsWithoutTheLink() {
        long project = insertProject(null);
        long task = insertTask(project);
        long event = insertEvent(project, task);

        delete("task", "task_id", task);

        assertThat(exists("calendar_event", "event_id", event)).isTrue();
        assertThat(longColumn("calendar_event", "task_id", "event_id", event)).isNull();
        // Project cua su kien la lien ket rieng, khong mat theo task (SRS E4, E5).
        assertThat(longColumn("calendar_event", "project_id", "event_id", event)).isEqualTo(project);
    }

    @Test
    void deletingAReminderKeepsItsNotificationLog() {
        long reminder = insertTaskReminder(insertTask(null));
        long notification = insertNotification(reminder);

        delete("reminder", "reminder_id", reminder);

        assertThat(exists("notification_log", "notification_id", notification)).isTrue();
        assertThat(longColumn("notification_log", "reminder_id", "notification_id", notification)).isNull();
    }

    // ---- CASCADE: dong con bi xoa theo ----

    @Test
    void deletingATaskDeletesItsSubtasks() {
        long parent = insertTask(null);
        long subtask = insertSubtask(parent);

        delete("task", "task_id", parent);

        assertThat(exists("task", "task_id", subtask)).isFalse();
    }

    @Test
    void deletingATaskRemovesItsTagLinksButKeepsTheTag() {
        long task = insertTask(null);
        long tag = insertTag();
        linkTag(task, tag);

        delete("task", "task_id", task);

        assertThat(count("select count(*) from core.task_tag where task_id = ?", task)).isZero();
        assertThat(exists("tag", "tag_id", tag)).isTrue();
    }

    @Test
    void deletingATagRemovesItsLinksButKeepsTheTask() {
        long task = insertTask(null);
        long tag = insertTag();
        linkTag(task, tag);

        delete("tag", "tag_id", tag);

        assertThat(count("select count(*) from core.task_tag where tag_id = ?", tag)).isZero();
        assertThat(exists("task", "task_id", task)).isTrue();
    }

    @Test
    void deletingATaskDeletesItsReminders() {
        long task = insertTask(null);
        long reminder = insertTaskReminder(task);

        delete("task", "task_id", task);

        assertThat(exists("reminder", "reminder_id", reminder)).isFalse();
    }

    @Test
    void deletingAnEventDeletesItsReminders() {
        long event = insertEvent(null, null);
        long reminder = jdbc.queryForObject(
                "insert into core.reminder (event_id, remind_at) values (?, " + T1 + ") returning reminder_id",
                Long.class, event);

        delete("calendar_event", "event_id", event);

        assertThat(exists("reminder", "reminder_id", reminder)).isFalse();
    }

    @Test
    void deletingATaskDeletesItsRescheduleHistory() {
        long task = insertTask(null);
        jdbc.update("insert into core.task_reschedule_history (task_id, new_due_at) values (?, " + T1 + ")", task);

        delete("task", "task_id", task);

        assertThat(count("select count(*) from core.task_reschedule_history where task_id = ?", task)).isZero();
    }

    /** Xoa viec hay mot trong hai su kien thi de xuat ve no mat theo (SRS P12). */
    @Test
    void deletingATaskOrEitherEventDeletesItsSuggestions() {
        long task = insertTask(null);
        long first = insertEvent(null, null);
        long second = insertEvent(null, null);
        long third = insertEvent(null, null);
        long aboutTask = insertSuggestion("'OVERDUE', " + task + ", null, null");
        long clash = insertSuggestion("'CLASH', null, " + first + ", " + second);
        long otherClash = insertSuggestion("'CLASH', null, " + second + ", " + third);

        delete("task", "task_id", task);
        delete("calendar_event", "event_id", first);
        assertThat(exists("suggestion", "suggestion_id", aboutTask)).isFalse();
        assertThat(exists("suggestion", "suggestion_id", clash)).isFalse();
        assertThat(exists("suggestion", "suggestion_id", otherClash)).isTrue();

        delete("calendar_event", "event_id", third);
        assertThat(exists("suggestion", "suggestion_id", otherClash)).isFalse();
        assertThat(exists("calendar_event", "event_id", second)).isTrue();
    }

    /** Xoa nguon thi AI quen ngay (BR-22, BR-25): khong con vector nao de tim thay, ke ca cua subtask xoa theo. */
    @Test
    void deletingASourceDeletesItsVector() {
        long task = insertTask(null);
        long subtask = insertSubtask(task);
        long event = insertEvent(null, null);
        long memory = jdbc.queryForObject("insert into ai.memory (content, source, created_at, updated_at)"
                + " values ('zz-test-memory', 'MANUAL', now(), now()) returning memory_id", Long.class);
        insertVector("task_id", task);
        insertVector("task_id", subtask);
        insertVector("event_id", event);
        insertVector("memory_id", memory);

        delete("task", "task_id", task);
        delete("calendar_event", "event_id", event);
        jdbc.update("delete from ai.memory where memory_id = ?", memory);

        assertThat(jdbc.queryForObject("select count(*) from ai.embedding where task_id in (?, ?) or event_id = ?"
                + " or memory_id = ?", Long.class, task, subtask, event, memory)).isZero();
    }

    // ---- Day chuyen: cac quy tac noi tiep nhau ----

    @Test
    void deletingAParentTaskCascadesThroughItsSubtasksButKeepsTheNotificationLog() {
        long parent = insertTask(null);
        long subtask = insertSubtask(parent);
        long subtaskReminder = insertTaskReminder(subtask);
        long notification = insertNotification(subtaskReminder);
        long waitingForSubtask = insertTask(null);
        jdbc.update("update core.task set blocked_by_task_id = ? where task_id = ?", subtask, waitingForSubtask);

        delete("task", "task_id", parent);

        // Cha xoa thi subtask xoa theo, nhac viec cua subtask xoa theo.
        assertThat(exists("task", "task_id", subtask)).isFalse();
        assertThat(exists("reminder", "reminder_id", subtaskReminder)).isFalse();
        // Nhat ky gui van giu (chi mat lien ket), task cho subtask duoc mo chan.
        assertThat(exists("notification_log", "notification_id", notification)).isTrue();
        assertThat(longColumn("notification_log", "reminder_id", "notification_id", notification)).isNull();
        assertThat(longColumn("task", "blocked_by_task_id", "task_id", waitingForSubtask)).isNull();
    }

    // ---- Ham phu ----

    private long insertGoal() {
        return jdbc.queryForObject("insert into core.goal (name) values ('zz-test-goal') returning goal_id", Long.class);
    }

    private long insertProject(Long goalId) {
        return jdbc.queryForObject("insert into core.project (name, goal_id) values ('zz-test-project', ?) returning project_id",
                Long.class, goalId);
    }

    private long insertTask(Long projectId) {
        return jdbc.queryForObject("insert into core.task (title, project_id) values ('zz-test-task', ?) returning task_id",
                Long.class, projectId);
    }

    private long insertSubtask(long parentId) {
        return jdbc.queryForObject(
                "insert into core.task (title, parent_task_id) values ('zz-test-subtask', ?) returning task_id",
                Long.class, parentId);
    }

    private long insertTag() {
        return jdbc.queryForObject("insert into core.tag (name) values ('zz-test-tag') returning tag_id", Long.class);
    }

    private void linkTag(long taskId, long tagId) {
        jdbc.update("insert into core.task_tag (task_id, tag_id) values (?, ?)", taskId, tagId);
    }

    private long insertEvent(Long projectId, Long taskId) {
        return jdbc.queryForObject("insert into core.calendar_event (title, start_at, end_at, project_id, task_id) "
                + "values ('zz-test-event', " + T1 + ", " + T2 + ", ?, ?) returning event_id", Long.class, projectId, taskId);
    }

    private long insertTaskReminder(long taskId) {
        return jdbc.queryForObject(
                "insert into core.reminder (task_id, remind_at) values (?, " + T1 + ") returning reminder_id",
                Long.class, taskId);
    }

    private long insertNotification(long reminderId) {
        return jdbc.queryForObject("insert into core.notification_log (reminder_id, message, status) "
                + "values (?, 'zz-test', 'SENT') returning notification_id", Long.class, reminderId);
    }

    /** targets: kind, task_id, event_id, other_event_id. */
    private long insertSuggestion(String targets) {
        return jdbc.queryForObject("insert into core.suggestion (kind, task_id, event_id, other_event_id, situation,"
                + " suggested_on, message, mode) values (" + targets + ", 'zz-test ' || gen_random_uuid(),"
                + " '2031-03-20', 'zz-test', 'SILENT') returning suggestion_id", Long.class);
    }

    private void insertVector(String column, long id) {
        jdbc.update("insert into ai.embedding (" + column + ", content_hash, embedding)"
                + " values (?, 'zz', array_fill(0, array[1024])::vector)", id);
    }

    /** Ten bang, ten cot la hang so trong test nay (khong den tu nguoi dung), nen ghep chuoi la an toan. */
    private void delete(String table, String idColumn, long id) {
        jdbc.update("delete from core." + table + " where " + idColumn + " = ?", id);
    }

    private boolean exists(String table, String idColumn, long id) {
        return count("select count(*) from core." + table + " where " + idColumn + " = ?", id) > 0;
    }

    private Long longColumn(String table, String column, String idColumn, long id) {
        return jdbc.queryForObject("select " + column + " from core." + table + " where " + idColumn + " = ?",
                Long.class, id);
    }

    private long count(String sql, long id) {
        return jdbc.queryForObject(sql, Long.class, id);
    }
}
