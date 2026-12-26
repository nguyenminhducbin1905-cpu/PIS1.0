package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dh13c4.minhduc.backend.support.ApiCalls;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Nut Hoi Claude mac dinh TAT (SRS H9): khong xem truoc, khong gui; cac lan da gui truoc do van xem va xoa duoc. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClaudeSwitchedOffTest {

    private static final String PATH = "/api/ai/claude-requests";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;

    @BeforeEach
    void logIn() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
    }

    /** Ban khong khai bao gi thi tat; ban thuc nghiem thi tat du .env dang bat. */
    @Test
    void itIsOffUnlessTheOwnerTurnsItOn() throws IOException {
        assertThat(enabledIn("application.properties", null)).isEqualTo("false");
        assertThat(enabledIn("application.properties", "true")).isEqualTo("true");
        assertThat(enabledIn("application-exp.properties", "true")).isEqualTo("false");
    }

    @Test
    void neitherAPreviewNorASendGoesThrough() throws Exception {
        long draft = jdbc.queryForObject("insert into ai.claude_request (question, context, status, created_at)"
                + " values ('zz', 'zz', 'DRAFT', now()) returning claude_request_id", Long.class);

        api.post(PATH, """
                {"question":"zz","openTasks":false,"finishedTasks":false,"calendar":false,"taskDescriptions":false,
                 "rescheduleReasons":false,"eventDetails":false,"memoryIds":[]}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLAUDE_DISABLED"));
        api.post(PATH + "/" + draft + "/send", "{\"removedLines\":[]}")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLAUDE_DISABLED"));

        assertThat(jdbc.queryForList("select status from ai.claude_request where question = 'zz'", String.class))
                .containsExactly("DRAFT");
    }

    @Test
    void whatWasSentBeforeCanStillBeReadAndDeleted() throws Exception {
        long sent = jdbc.queryForObject("insert into ai.claude_request"
                + " (question, context, status, answer, created_at, sent_at, finished_at)"
                + " values ('zz', 'zz', 'DONE', 'zz-trả lời', now(), now(), now()) returning claude_request_id",
                Long.class);

        api.get(PATH).andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.requests[?(@.id == " + sent + ")].answer").value("zz-trả lời"));
        api.delete(PATH + "/" + sent).andExpect(status().isNoContent());
    }

    private static String enabledIn(String file, String variable) throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        if (variable != null) {
            environment.getPropertySources().addFirst(
                    new MapPropertySource("env", java.util.Map.of("APP_CLAUDE_ENABLED", variable)));
        }
        String value = PropertiesLoaderUtils.loadProperties(new ClassPathResource(file)).getProperty("app.claude.enabled");
        return environment.resolvePlaceholders(value);
    }
}
