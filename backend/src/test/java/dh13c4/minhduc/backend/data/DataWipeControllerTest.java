package dh13c4.minhduc.backend.data;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.data.DataTables.Table;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.telegram.RecentTalk;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Xoa toan bo (SRS D8, D9) qua DB that pis_test. Chay trong transaction cua test (service xoa dung muc mac dinh nen nhap
 * vao duoc) va rollback o cuoi: du lieu cua pis_test con nguyen sau test. Cau hinh test bat Xoa toan bo voi ten "test".
 * Truong hop dang tat nam o DataWipeServiceTest (khong can CSDL).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DataWipeControllerTest {

    private static final Instant AT = Instant.parse("2032-07-14T03:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RecentTalk recentTalk;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;

    @BeforeEach
    void seed() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        long goal = id("insert into core.goal (name) values ('zz-wipe-goal') returning goal_id");
        long project = id("insert into core.project (goal_id, name) values (?, 'zz-wipe-project') returning project_id",
                goal);
        long task = id("insert into core.task (project_id, title, due_at) values (?, 'zz-wipe-task', ?) returning task_id",
                project, Timestamp.from(AT));
        long subtask = id("insert into core.task (project_id, parent_task_id, title) values (?, ?, 'zz-wipe-sub')"
                + " returning task_id", project, task);
        long blocker = id("insert into core.task (title) values ('zz-wipe-blocker') returning task_id");
        // Task bi chan boi mot task id lon hon: xoa ca bang trong mot cau van dung voi khoa ngoai tu tro.
        jdbc.update("update core.task set blocked_by_task_id = ? where task_id = ?", blocker, task);
        long tag = id("insert into core.tag (name) values (?) returning tag_id", "zz-wipe-" + System.nanoTime());
        jdbc.update("insert into core.task_tag (task_id, tag_id) values (?, ?)", subtask, tag);
        long event = id("insert into core.calendar_event (task_id, title, start_at, end_at) values (?, 'zz-wipe-event',"
                + " ?, ?) returning event_id", task, Timestamp.from(AT), Timestamp.from(AT));
        long reminder = id("insert into core.reminder (event_id, remind_at) values (?, ?) returning reminder_id", event,
                Timestamp.from(AT));
        jdbc.update("insert into core.notification_log (reminder_id, message, status) values (?, 'zz-wipe', 'SENT')",
                reminder);
        jdbc.update("insert into core.task_reschedule_history (task_id, old_due_at, new_due_at) values (?, null, ?)",
                task, Timestamp.from(AT));
        jdbc.update("insert into core.suggestion (kind, situation, suggested_on, message, mode, task_id)"
                + " values ('OVERDUE', 'zz-wipe', date '2032-07-14', 'zz-wipe', 'SILENT', ?)", task);
        jdbc.update("insert into ai.ai_log (asked_at, outcome, model_calls, tokens_in, tokens_out, duration_ms)"
                + " values (?, 'OFFLINE', 0, 0, 0, 3)", Timestamp.from(AT));
        long memory = id("insert into ai.memory (content, source, created_at, updated_at)"
                + " values ('zz-wipe-memory', 'MANUAL', ?, ?) returning memory_id",
                Timestamp.from(AT), Timestamp.from(AT));
        for (String source : List.of("task_id:" + task, "event_id:" + event, "memory_id:" + memory)) {
            String[] key = source.split(":");
            jdbc.update("insert into ai.embedding (" + key[0] + ", content_hash, embedding)"
                    + " values (?, 'zz', array_fill(0, array[1024])::vector)", Long.valueOf(key[1]));
        }
        jdbc.update("insert into ai.claude_request (question, context, status, created_at) values ('zz-wipe', 'zz-wipe',"
                + " 'DRAFT', ?)", Timestamp.from(AT));
    }

    @Test
    void wipeEmptiesEveryDataTableAndKeepsTheAccount() throws Exception {
        Map<String, Integer> before = countsOf(DataTables.ALL);
        int migrations = count("core.flyway_schema_history");
        recentTalk.add("zz-wipe", "zz-wipe");

        String body = api.post("/api/data/wipe", request(adminPassword, "test"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<List<String>>read(body, "$.deleted[*].name"))
                .containsExactlyElementsOf(DataTables.dataTables().stream().map(Table::name).toList());
        assertThat(JsonPath.<List<String>>read(body, "$.deleted[*].group")).containsOnly("DATA");
        for (Table table : DataTables.dataTables()) {
            int had = before.get(table.qualifiedName());
            assertThat(JsonPath.<List<Integer>>read(body, "$.deleted[?(@.name == '" + table.name() + "')].count"))
                    .as(table.name()).containsExactly(had);
            assertThat(had).as("du lieu mau co mat o %s", table.name()).isPositive();
            assertThat(count(table.qualifiedName())).as("%s da trong", table.name()).isZero();
        }
        assertThat(count("core.app_user")).isEqualTo(before.get("core.app_user")).isPositive();
        assertThat(count("core.flyway_schema_history")).isEqualTo(migrations);
        assertThat(count("ai.embedding")).as("vector mat theo du lieu goc").isZero();
        assertThat(recentTalk.turns()).as("quen ca may cau vua noi (QG7)").isEmpty();
        assertThat(JsonPath.<Integer>read(body, "$.recheckAfterSeconds")).isEqualTo(DataWipeService.recheckAfterSeconds());

        // Tai khoan giu nguyen nen phien dang nhap van dung duoc.
        api.get("/api/clock").andExpect(status().isOk());
    }

    @Test
    void aWrongEnvironmentNameDeletesNothing() throws Exception {
        Map<String, Integer> before = countsOf(DataTables.ALL);

        api.post("/api/data/wipe", request(adminPassword, "Test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_MISMATCH"));

        assertThat(countsOf(DataTables.ALL)).isEqualTo(before);
    }

    @Test
    void aWrongPasswordIs400NotLogoutAndDeletesNothing() throws Exception {
        Map<String, Integer> before = countsOf(DataTables.ALL);

        api.post("/api/data/wipe", request(adminPassword + "-sai", "test"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_MISMATCH"));

        assertThat(countsOf(DataTables.ALL)).isEqualTo(before);
        api.get("/api/clock").andExpect(status().isOk());
    }

    @Test
    void missingFieldsAreRejected() throws Exception {
        api.post("/api/data/wipe", "{\"instanceName\":\"test\"}").andExpect(status().isBadRequest());
        api.post("/api/data/wipe", "{\"password\":\"x\",\"instanceName\":\" \"}").andExpect(status().isBadRequest());
        assertThat(count("core.task")).isPositive();
    }

    @Test
    void wipeNeedsAToken() throws Exception {
        mockMvc.perform(post("/api/data/wipe").contentType(MediaType.APPLICATION_JSON).content(request("x", "test")))
                .andExpect(status().isUnauthorized());
        assertThat(count("core.task")).isPositive();
    }

    private static String request(String password, String instanceName) {
        return "{\"password\":\"" + password.replace("\\", "\\\\").replace("\"", "\\\"")
                + "\",\"instanceName\":\"" + instanceName + "\"}";
    }

    private long id(String sql, Object... args) {
        Long id = jdbc.queryForObject(sql, Long.class, args);
        assertThat(id).isNotNull();
        return id;
    }

    private Map<String, Integer> countsOf(List<Table> tables) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        tables.forEach(table -> counts.put(table.qualifiedName(), count(table.qualifiedName())));
        return counts;
    }

    private int count(String table) {
        Integer count = jdbc.queryForObject("select count(*)::int from " + table, Integer.class);
        return count == null ? 0 : count;
    }
}
