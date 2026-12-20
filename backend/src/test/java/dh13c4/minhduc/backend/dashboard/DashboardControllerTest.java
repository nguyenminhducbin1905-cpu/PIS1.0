package dh13c4.minhduc.backend.dashboard;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.user.AppUserRepository;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trang Thong ke (SRS S1, S6 den S9) qua DB that pis_test, dong ho co dinh 10:00 14/07/2032 gio Viet Nam (nhu
 * TodayControllerTest), rollback o cuoi. Du lieu mau ghi bang SQL de dat duoc moc tao, xong, huy trong nam 2032; ky
 * 08/07 den 14/07/2032 chi co du lieu cua test nen so lieu cua ky la chinh xac. "Dang mo hien tai" tinh moi task nen
 * khong kiem so tuyet doi.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardControllerTest {

    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");
    private static final String PERIOD = "/api/dashboard?from=2032-07-08&to=2032-07-14";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AppUserRepository users;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private ZoneId zone;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = ZoneId.of(users.findByUsername(adminUsername).orElseThrow().getTimezone());
    }

    @Test
    void thePeriodShowsFlowOutcomesProjectsAndPostponements() throws Exception {
        long project = id("insert into core.project (name, status) values ('zz-dash-project', 'ARCHIVED')"
                + " returning project_id");
        long onTime = id("insert into core.task (title, status, progress, due_at, completed_at, created_at)"
                + " values ('zz-dash-on-time', 'DONE', 100, ?, ?, ?) returning task_id",
                local("2032-07-10T23:59"), local("2032-07-10T20:00"), local("2032-07-09T08:00"));
        long overdue = id("insert into core.task (project_id, title, due_at, created_at)"
                + " values (?, 'zz-dash-overdue', ?, ?) returning task_id",
                project, local("2032-07-12T23:59"), local("2032-07-09T08:00"));
        id("insert into core.task (title, status, due_at, cancelled_at, created_at)"
                + " values ('zz-dash-dropped', 'CANCELLED', ?, ?, ?) returning task_id",
                local("2032-07-11T23:59"), local("2032-07-12T08:00"), local("2032-07-09T08:00"));
        jdbc.update("insert into core.task_reschedule_history (task_id, old_due_at, new_due_at, created_at)"
                + " values (?, ?, ?, ?)", overdue, local("2032-07-11T23:59"), local("2032-07-12T23:59"),
                local("2032-07-11T21:00"));

        String body = api.get(PERIOD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(body, "$.timezone")).isEqualTo(zone.getId());
        assertThat(JsonPath.<String>read(body, "$.from")).isEqualTo("2032-07-08");
        assertThat(JsonPath.<String>read(body, "$.to")).isEqualTo("2032-07-14");
        assertThat(JsonPath.<List<Object>>read(body, "$.flow.days")).hasSize(7);
        assertThat(JsonPath.<Integer>read(body, "$.flow.created")).isEqualTo(3);
        assertThat(JsonPath.<Integer>read(body, "$.flow.done")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.flow.cancelled")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.flow.net")).isEqualTo(1);
        assertThat(JsonPath.<List<Integer>>read(body, "$.flow.days[?(@.date == '2032-07-09')].created"))
                .containsExactly(3);

        assertThat(JsonPath.<Integer>read(body, "$.outcomes.onTimeNotPostponed")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.outcomes.overdueOpen")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.outcomes.cancelledAfterDue")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.outcomes.denominator")).isEqualTo(3);
        assertThat(JsonPath.<Object>read(body, "$.outcomes.onTimeRate")).as("mau so duoi 10").isNull();
        assertThat(JsonPath.<Integer>read(body, "$.outcomes.minSample")).isEqualTo(DashboardRules.MIN_SAMPLE);

        String projectRow = "$.projects[?(@.projectId == " + project + ")]";
        assertThat(JsonPath.<List<Boolean>>read(body, projectRow + ".projectClosed")).containsExactly(true);
        assertThat(JsonPath.<List<String>>read(body, projectRow + ".projectName")).containsExactly("zz-dash-project");
        assertThat(JsonPath.<List<Integer>>read(body, projectRow + ".outcomes.overdueOpen")).containsExactly(1);
        assertThat(JsonPath.<List<Integer>>read(body, "$.projects[?(@.projectId == null)].outcomes.denominator"))
                .containsExactly(2);

        assertThat(JsonPath.<Integer>read(body, "$.postponements.count")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.postponements.tasks")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body, "$.postponements.top[0].taskId")).isEqualTo((int) overdue);
        assertThat(JsonPath.<String>read(body, "$.postponements.top[0].title")).isEqualTo("zz-dash-overdue");
        assertThat(onTime).isPositive();
    }

    @Test
    void theDefaultPeriodIsTheLastSevenDays() throws Exception {
        api.get("/api/dashboard")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2032-07-08"))
                .andExpect(jsonPath("$.to").value("2032-07-14"))
                .andExpect(jsonPath("$.today").value("2032-07-14"));
        api.get("/api/dashboard?from=2032-06-01")
                .andExpect(jsonPath("$.to").value("2032-06-07"));
    }

    @Test
    void doneInTheLastSevenDaysMatchesTheTodayPage() throws Exception {
        id("insert into core.task (title, status, progress, completed_at) values ('zz-dash-done', 'DONE', 100, ?)"
                + " returning task_id", local("2032-07-13T05:30"));

        String dashboard = api.get("/api/dashboard").andReturn().getResponse().getContentAsString();
        String today = api.get("/api/today").andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Integer>read(dashboard, "$.flow.done"))
                .isEqualTo(JsonPath.<Integer>read(today, "$.doneLast7Days"))
                .isPositive();
    }

    @Test
    void aBadPeriodIs400() throws Exception {
        api.get("/api/dashboard?from=2032-07-14&to=2032-07-13").andExpect(status().isBadRequest());
        api.get("/api/dashboard?from=2032-01-01&to=2033-01-01").andExpect(status().isBadRequest());
    }

    @Test
    void theDashboardNeedsAToken() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    private Timestamp local(String localDateTime) {
        return Timestamp.from(LocalDateTime.parse(localDateTime).atZone(zone).toInstant());
    }

    private long id(String sql, Object... args) {
        Long id = jdbc.queryForObject(sql, Long.class, args);
        assertThat(id).isNotNull();
        return id;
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
