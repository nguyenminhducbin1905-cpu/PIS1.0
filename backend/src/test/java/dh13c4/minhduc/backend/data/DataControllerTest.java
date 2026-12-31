package dh13c4.minhduc.backend.data;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.data.DataTables.Table;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.user.AppUserRepository;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Xuat va tom tat (SRS D1 den D6) qua DB that pis_test.
 *
 * <p>KHONG dung @Transactional nhu cac test khac: service xuat phai mo transaction REPEATABLE READ cua rieng no, ma ben
 * trong transaction cua test thi Spring bo qua muc co lap da khai va service tu choi chay (dung y do, xem test cuoi).
 * Vi vay du lieu mau duoc ghi that (commit) va xoa theo id o @AfterEach. Test chi so du lieu cua chinh no theo id, va so
 * dem trong file voi so dong that cua CSDL ngay luc do (test chay tuan tu nen khong ai ghi xen vao).
 */
@SpringBootTest
@AutoConfigureMockMvc
class DataControllerTest {

    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");
    private static final Instant DUE = Instant.parse("2032-07-20T16:59:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private DataExportService exportService;

    @Autowired
    private AppUserRepository users;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private ZoneId zone;
    private long goal;
    private long project;
    private long parentTask;
    private long subtask;
    private long tag;
    private long event;
    private long reminder;
    private long notification;
    private long suggestion;
    private long aiLog;
    private long memory;
    private long claudeRequest;

    @BeforeEach
    void seed() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = ZoneId.of(users.findByUsername(adminUsername).orElseThrow().getTimezone());

        goal = insert("insert into core.goal (name, due_date) values ('zz-export-goal', date '2032-08-01')"
                + " returning goal_id");
        project = insert("insert into core.project (goal_id, name) values (?, 'zz-export-project') returning project_id",
                goal);
        parentTask = insert("insert into core.task (project_id, title, due_at) values (?, 'zz-export-parent', ?)"
                + " returning task_id", project, Timestamp.from(DUE));
        subtask = insert("insert into core.task (project_id, parent_task_id, title) values (?, ?, 'zz-export-sub')"
                + " returning task_id", project, parentTask);
        tag = insert("insert into core.tag (name) values (?) returning tag_id", "zz-export-" + System.nanoTime());
        jdbc.update("insert into core.task_tag (task_id, tag_id) values (?, ?)", parentTask, tag);
        event = insert("insert into core.calendar_event (task_id, title, start_at, end_at) values (?, 'zz-export-event',"
                + " ?, ?) returning event_id", parentTask, Timestamp.from(NOW), Timestamp.from(NOW));
        reminder = insert("insert into core.reminder (task_id, remind_at) values (?, ?) returning reminder_id",
                parentTask, Timestamp.from(DUE));
        notification = insert("insert into core.notification_log (reminder_id, message, status)"
                + " values (?, 'zz-export-log', 'SENT') returning notification_id", reminder);
        jdbc.update("insert into core.task_reschedule_history (task_id, old_due_at, new_due_at) values (?, null, ?)",
                parentTask, Timestamp.from(DUE));
        suggestion = insert("insert into core.suggestion (kind, situation, suggested_on, message, mode, task_id)"
                + " values ('OVERDUE', 'zz-export', date '2032-07-14', 'zz-export-suggestion', 'SILENT', ?)"
                + " returning suggestion_id", parentTask);
        aiLog = insert("insert into ai.ai_log (asked_at, outcome, functions, model, model_calls, tokens_in, tokens_out,"
                + " duration_ms) values (?, 'ANSWERED', 'AGENDA', 'zz-export-model', 1, 1166, 25, 654)"
                + " returning ai_log_id", Timestamp.from(NOW));
        memory = insert("insert into ai.memory (content, source, created_at, updated_at)"
                + " values ('zz-export-memory', 'CHAT', ?, ?) returning memory_id",
                Timestamp.from(NOW), Timestamp.from(NOW));
        claudeRequest = insert("insert into ai.claude_request (question, context, status, answer, model, tokens_in,"
                + " tokens_out, usd, created_at, sent_at, finished_at) values ('zz-export-question', 'zz-export-sent',"
                + " 'DONE', 'zz-export-answer', 'zz-export-model', 2000, 1500, 0.019, ?, ?, ?)"
                + " returning claude_request_id", Timestamp.from(NOW), Timestamp.from(NOW), Timestamp.from(NOW));
    }

    @AfterEach
    void cleanUp() {
        // Xoa task cha keo theo subtask, task_tag, reminder, lich su doi han, de xuat (CASCADE); con lai xoa theo id.
        jdbc.update("delete from core.task where task_id = ?", parentTask);
        jdbc.update("delete from core.notification_log where notification_id = ?", notification);
        jdbc.update("delete from core.calendar_event where event_id = ?", event);
        jdbc.update("delete from core.tag where tag_id = ?", tag);
        jdbc.update("delete from core.project where project_id = ?", project);
        jdbc.update("delete from core.goal where goal_id = ?", goal);
        jdbc.update("delete from ai.ai_log where ai_log_id = ?", aiLog);
        jdbc.update("delete from ai.memory where memory_id = ?", memory);
        jdbc.update("delete from ai.claude_request where claude_request_id = ?", claudeRequest);
    }

    @Test
    void exportHasTheHeaderAndEveryTableInForeignKeyOrderWithMatchingCounts() throws Exception {
        String body = body(api.get("/api/data/export").andExpect(status().isOk()).andReturn());

        assertThat(JsonPath.<String>read(body, "$.format")).isEqualTo("pis-export");
        assertThat(JsonPath.<Integer>read(body, "$.formatVersion")).isEqualTo(1);
        assertThat(JsonPath.<String>read(body, "$.exportedAt")).isEqualTo("2032-07-14T03:00:00Z");
        assertThat(JsonPath.<String>read(body, "$.timezone")).isEqualTo(zone.getId());
        assertThat(JsonPath.<String>read(body, "$.schemaVersion")).isEqualTo(jdbc.queryForObject("""
                select version from core.flyway_schema_history
                where success and version is not null order by installed_rank desc limit 1
                """, String.class));
        assertThat(JsonPath.<List<String>>read(body, "$.tables[*].name"))
                .containsExactlyElementsOf(DataTables.ALL.stream().map(Table::name).toList());

        for (Table table : DataTables.ALL) {
            String path = "$.tables[?(@.name == '" + table.name() + "')]";
            int count = JsonPath.<List<Integer>>read(body, path + ".count").getFirst();
            int rows = JsonPath.<List<List<Object>>>read(body, path + ".rows").getFirst().size();
            assertThat(count).as("count = so phan tu rows cua %s", table.name()).isEqualTo(rows);
            assertThat(count).as("count = so dong that cua %s", table.name()).isEqualTo(countInDatabase(table));
            assertThat(count).as("du lieu mau co mat o %s", table.name()).isPositive();
        }
    }

    @Test
    void rowsKeepTheDatabaseShape() throws Exception {
        String body = body(api.get("/api/data/export").andExpect(status().isOk()).andReturn());

        Map<String, Object> parent = row(body, "task", "task_id", parentTask);
        assertThat(parent).containsEntry("title", "zz-export-parent")
                .containsEntry("project_id", (int) project)
                .containsEntry("due_at", DUE.toString())
                .containsEntry("description", null)
                .doesNotContainKeys("progressPercent", "blocked", "effectiveDueAt");
        assertThat(row(body, "task", "task_id", subtask)).containsEntry("parent_task_id", (int) parentTask)
                .containsEntry("due_at", null);
        assertThat(row(body, "goal", "goal_id", goal)).containsEntry("due_date", "2032-08-01");
        assertThat(row(body, "calendar_event", "event_id", event)).containsEntry("is_all_day", false)
                .containsEntry("task_id", (int) parentTask);
        assertThat(JsonPath.<List<Object>>read(body,
                "$.tables[?(@.name == 'task_tag')].rows[?(@.task_id == " + parentTask + " && @.tag_id == " + tag + ")]"))
                .hasSize(1);
        assertThat(row(body, "notification_log", "notification_id", notification))
                .containsEntry("reminder_id", (int) reminder);
        assertThat(row(body, "suggestion", "suggestion_id", suggestion)).containsEntry("task_id", (int) parentTask)
                .containsEntry("suggested_on", "2032-07-14").containsEntry("message", "zz-export-suggestion")
                .containsEntry("answer", null);
        assertThat(row(body, "ai_log", "ai_log_id", aiLog)).containsEntry("asked_at", NOW.toString())
                .containsEntry("functions", "AGENDA").containsEntry("duration_ms", 654);
        assertThat(row(body, "memory", "memory_id", memory)).containsEntry("content", "zz-export-memory")
                .containsEntry("source", "CHAT").containsEntry("created_at", NOW.toString());
        assertThat(row(body, "claude_request", "claude_request_id", claudeRequest))
                .containsEntry("context", "zz-export-sent").containsEntry("answer", "zz-export-answer")
                .containsEntry("answer_cut", false).containsEntry("usd", 0.019)
                .containsEntry("sent_at", NOW.toString());

        List<Long> taskIds = JsonPath.<List<Number>>read(body, "$.tables[?(@.name == 'task')].rows[*].task_id")
                .stream().map(Number::longValue).toList();
        assertThat(taskIds).as("dong xep theo khoa chinh tang dan").isSorted();
    }

    @Test
    void theAccountExportsOnlyItsAllowedColumns() throws Exception {
        String body = body(api.get("/api/data/export").andExpect(status().isOk()).andReturn());

        List<Map<String, Object>> accounts = JsonPath.read(body, "$.tables[?(@.name == 'app_user')].rows[*]");
        assertThat(accounts).isNotEmpty().allSatisfy(account -> assertThat(account.keySet())
                .containsExactlyInAnyOrderElementsOf(DataTables.ALL.getFirst().exportedColumns()));
        assertThat(body).doesNotContain("password_hash", "telegram_chat_id");
    }

    @Test
    void exportIsADownloadThatIsNeverCached() throws Exception {
        MvcResult result = api.get("/api/data/export").andExpect(status().isOk()).andReturn();

        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm").format(LocalDateTime.ofInstant(NOW, zone));
        assertThat(result.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .startsWith("attachment")
                .contains("filename=\"pis-export-" + stamp + ".json\"");
        assertThat(result.getResponse().getHeader(HttpHeaders.CACHE_CONTROL)).contains("no-store");
    }

    @Test
    void summaryCountsEveryTableInOrderAndShowsTheWipeSwitch() throws Exception {
        String body = body(api.get("/api/data/summary").andExpect(status().isOk()).andReturn());

        assertThat(JsonPath.<List<String>>read(body, "$.tables[*].name"))
                .containsExactlyElementsOf(DataTables.ALL.stream().map(Table::name).toList());
        for (Table table : DataTables.ALL) {
            assertThat(JsonPath.<List<Integer>>read(body, "$.tables[?(@.name == '" + table.name() + "')].count"))
                    .as(table.name()).containsExactly(countInDatabase(table));
            assertThat(JsonPath.<List<String>>read(body, "$.tables[?(@.name == '" + table.name() + "')].group"))
                    .as("nhom cua %s", table.name()).containsExactly(table.group().name());
        }
        // Cau hinh test bat Xoa toan bo voi ten "test" (src/test/resources/config/application.properties).
        assertThat(JsonPath.<Boolean>read(body, "$.wipeEnabled")).isTrue();
        assertThat(JsonPath.<String>read(body, "$.instanceName")).isEqualTo("test");
    }

    @Test
    void bothNeedAToken() throws Exception {
        mockMvc.perform(get("/api/data/export")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/data/summary")).andExpect(status().isUnauthorized());
    }

    @Test
    void exportRefusesToRunInsideAnotherTransaction() {
        // Ben trong mot transaction READ COMMITTED co san, Spring bo qua REPEATABLE READ cua service: thieu anh chup
        // chung thi tu choi, khong xuat ban lech (SRS D4). Cac test o tren xanh nghia la duong binh thuong dung muc dung.
        TransactionTemplate outer = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> outer.executeWithoutResult(status -> exportService.export()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("REPEATABLE READ");
    }

    private long insert(String sql, Object... args) {
        Long id = jdbc.queryForObject(sql, Long.class, args);
        assertThat(id).isNotNull();
        return id;
    }

    private int countInDatabase(Table table) {
        Integer count = jdbc.queryForObject("select count(*)::int from " + table.qualifiedName(), Integer.class);
        return count == null ? 0 : count;
    }

    private static Map<String, Object> row(String body, String table, String key, long id) {
        List<Map<String, Object>> rows = JsonPath.read(body,
                "$.tables[?(@.name == '" + table + "')].rows[?(@." + key + " == " + id + ")]");
        assertThat(rows).as("%s %s = %s", table, key, id).hasSize(1);
        return rows.getFirst();
    }

    private static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }
}
