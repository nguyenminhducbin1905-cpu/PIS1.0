package dh13c4.minhduc.backend.memory;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.support.ApiCalls;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Quan ly Memory (SRS H12). Chay tren pis_test trong transaction cua test va tu rollback. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@RecordApplicationEvents
class MemoryControllerTest {

    private static final String BASE = "/api/ai/memories";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationEvents published;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
    }

    @Test
    void createListUpdateDeleteFlow() throws Exception {
        long first = create("zz-Cô Hạnh nhận bài qua email.", "MANUAL");
        long second = create("  zz-Bác Sơn thu tiền ngày 5.  ", "CHAT");

        String list = list();
        assertThat(JsonPath.<List<Integer>>read(list, "$[*].id")).as("moi luu dung truoc")
                .startsWith((int) second, (int) first);
        assertThat(JsonPath.<String>read(list, "$[0].content")).isEqualTo("zz-Bác Sơn thu tiền ngày 5.");
        assertThat(JsonPath.<String>read(list, "$[0].source")).isEqualTo("CHAT");
        String savedAt = JsonPath.read(list, "$[0].createdAt");

        api.put(BASE + "/" + second, "{\"content\":\" zz-Bác Sơn thu tiền ngày 6. \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("zz-Bác Sơn thu tiền ngày 6."))
                .andExpect(jsonPath("$.source").value("CHAT"))
                .andExpect(jsonPath("$.createdAt").value(savedAt));

        api.delete(BASE + "/" + second).andExpect(status().isNoContent());
        assertThat(JsonPath.<List<Integer>>read(list(), "$[*].id")).contains((int) first).doesNotContain((int) second);
    }

    /** Them va sua thi bao de lam vector moi (SRS H5); xoa thi DB tu xoa vector nen khong can bao. */
    @Test
    void addingAndEditingAskForANewVector() throws Exception {
        long id = create("zz-một", "MANUAL");
        assertThat(published.stream(MemoryChangedEvent.class)).hasSize(1);

        api.put(BASE + "/" + id, "{\"content\":\"zz-hai\"}").andExpect(status().isOk());
        assertThat(published.stream(MemoryChangedEvent.class)).hasSize(2);

        api.delete(BASE + "/" + id).andExpect(status().isNoContent());
        assertThat(published.stream(MemoryChangedEvent.class)).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"content\":\" \",\"source\":\"MANUAL\"}",
        "{\"source\":\"MANUAL\"}",
        "{\"content\":\"zz\"}",
        "{\"content\":\"zz\",\"source\":\"AI\"}"
    })
    void anIncompleteMemoryIsRejected(String json) throws Exception {
        api.post(BASE, json).andExpect(status().isBadRequest());
    }

    @Test
    void theLengthLimitIsTheOneOfTheColumn() throws Exception {
        create("z".repeat(1000), "MANUAL");
        api.post(BASE, json("z".repeat(1001), "MANUAL")).andExpect(status().isBadRequest());
        api.put(BASE + "/" + UNKNOWN_ID, "{\"content\":\"" + "z".repeat(1001) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownMemoriesAre404() throws Exception {
        api.put(BASE + "/" + UNKNOWN_ID, "{\"content\":\"zz\"}").andExpect(status().isNotFound());
        api.delete(BASE + "/" + UNKNOWN_ID).andExpect(status().isNotFound());
    }

    @Test
    void memoriesNeedAToken() throws Exception {
        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
    }

    private long create(String content, String source) throws Exception {
        String body = api.post(BASE, json(content, source)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private String list() throws Exception {
        return api.get(BASE).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private static String json(String content, String source) {
        return "{\"content\":\"" + content + "\",\"source\":\"" + source + "\"}";
    }
}
