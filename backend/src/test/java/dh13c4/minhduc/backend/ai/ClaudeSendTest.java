package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.ai.FakeWorker.Consulted;
import dh13c4.minhduc.backend.memory.MemoryCreateRequest;
import dh13c4.minhduc.backend.memory.MemoryService;
import dh13c4.minhduc.backend.memory.MemorySource;
import dh13c4.minhduc.backend.support.ApiCalls;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Dong y gui cho Claude (SRS H9), voi worker gia: Claude nhan dung ban da duyet, moi lan dong y chi goi mot lan, va moi
 * kieu hong deu co ly do. KHONG chay trong transaction cua test, vi viec gui nam o luong khac.
 */
@SpringBootTest(properties = "app.claude.enabled=true")
@AutoConfigureMockMvc
class ClaudeSendTest {

    private static final String PATH = "/api/ai/claude-requests";
    private static final Duration PATIENCE = Duration.ofSeconds(10);

    private static FakeWorker worker;

    @DynamicPropertySource
    static void useTheFakeWorker(DynamicPropertyRegistry registry) throws IOException {
        worker = new FakeWorker();
        registry.add("app.ai.worker-url", worker::baseUrl);
    }

    @AfterAll
    static void stopWorker() {
        worker.close();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MemoryService memories;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private final List<Long> memoryIds = new ArrayList<>();

    @BeforeEach
    void prepare() throws Exception {
        worker.reset();
        jdbc.update("delete from ai.claude_request");
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from ai.claude_request");
        jdbc.update("delete from ai.ai_log");
        memoryIds.forEach(memories::delete);
    }

    // ---- Gui dung ban da duyet ----

    @Test
    void claudeReceivesExactlyWhatWasApproved() throws Exception {
        memory("zz-giữ lại");
        memory("zz-riêng tư");
        String preview = preview("zz-Nên làm gì trước?");
        List<String> lines = JsonPath.<String>read(preview, "$.context").lines().toList();
        int secret = lines.indexOf("- zz-riêng tư");
        assertThat(secret).isPositive();

        String accepted = body(send(id(preview), "[" + secret + "]").andExpect(status().isAccepted()));
        String done = finished(id(preview));

        String approved = String.join("\n", lines.stream().filter(line -> !line.contains("zz-riêng tư")).toList());
        assertThat(JsonPath.<String>read(accepted, "$.status")).isIn("SENDING", "DONE");
        assertThat(worker.consulted()).containsExactly(new Consulted(
                approved + "\n\nzz-Nên làm gì trước?", "claude-sonnet-5-6", 8000, 180.0));
        assertThat(JsonPath.<String>read(done, "$.context")).as("luu dung nhung gi da gui").isEqualTo(approved);
        assertThat(JsonPath.<String>read(done, "$.status")).isEqualTo("DONE");
        assertThat(JsonPath.<String>read(done, "$.answer")).isEqualTo("Làm việc A trước.");
        assertThat(JsonPath.<Boolean>read(done, "$.answerCut")).isFalse();
        assertThat(JsonPath.<String>read(done, "$.model")).isEqualTo("claude-sonnet-5-6");
        assertThat(JsonPath.<Integer>read(done, "$.tokensIn")).isEqualTo(2000);
        assertThat(JsonPath.<Integer>read(done, "$.tokensOut")).isEqualTo(1500);
        assertThat(JsonPath.<Double>read(done, "$.usd")).as("2.000 x 2 + 1.500 x 10, chia mot trieu").isEqualTo(0.019);
    }

    @Test
    void anAnswerCutShortIsKeptAndMarked() throws Exception {
        worker.claude("""
                {"answer":"zz-dở dang","answerCut":true,"tokensIn":10,"tokensOut":8000,"failure":null,"detail":null}""");

        String done = sendAndWait();

        assertThat(JsonPath.<String>read(done, "$.status")).isEqualTo("DONE");
        assertThat(JsonPath.<Boolean>read(done, "$.answerCut")).isTrue();
    }

    /** Hoi AI trong nha bao nhieu lan cung khong ra khoi nha (BR-24). */
    @Test
    void askingTheHomeAiNeverReachesClaude() throws Exception {
        for (String question : List.of("mai có gì không", "xếp lại các việc khóa luận đang trễ", "hỏi Claude giúp tôi",
                "/homnay", "nhớ giúp tôi là zz")) {
            api.post("/api/ai/chat", "{\"question\":\"" + question + "\"}").andExpect(status().isOk());
        }

        assertThat(worker.consulted()).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from ai.claude_request", Integer.class)).isZero();
    }

    // ---- Moi lan dong y chi goi mot lan ----

    @Test
    void pressingManyTimesAsksClaudeOnce() throws Exception {
        long id = id(preview("zz"));
        worker.delay(Duration.ofMillis(300));
        try (ExecutorService hands = Executors.newFixedThreadPool(8)) {
            List<Future<Integer>> presses = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                presses.add(hands.submit(() -> send(id, "[]").andReturn().getResponse().getStatus()));
            }
            for (Future<Integer> press : presses) {
                assertThat(press.get()).isEqualTo(202);
            }
        }
        finished(id);
        send(id, "[]").andExpect(status().isAccepted()).andExpect(jsonPath("$.status").value("DONE"));

        assertThat(worker.consulted()).hasSize(1);
    }

    /** Khong tu thu lai: lan thu hai cung mat tien (SRS H9). */
    @ParameterizedTest
    @EnumSource(value = ClaudeFailure.class, names = {"EMPTY", "WORKER_OFF", "LOST"}, mode = Mode.EXCLUDE)
    void aFailureReportedByTheWorkerIsShownAndNeverRetried(ClaudeFailure failure) throws Exception {
        worker.claude("{\"answer\":\"\",\"answerCut\":false,\"tokensIn\":0,\"tokensOut\":0,\"failure\":\"" + failure
                + "\",\"detail\":\"Your credit balance is too low\"}");

        String done = sendAndWait();

        assertThat(JsonPath.<String>read(done, "$.status")).isEqualTo("FAILED");
        assertThat(JsonPath.<String>read(done, "$.failure")).isEqualTo(failure.name());
        assertThat(JsonPath.<String>read(done, "$.failureDetail")).isEqualTo("Your credit balance is too low");
        assertThat(done).doesNotContain("\"answer\"", "\"usd\"");
        assertThat(worker.consulted()).hasSize(1);
    }

    /** Claude nghi het so token cho phep: khong co cau tra loi nhung van mat tien, nen van phai ghi chi phi. */
    @Test
    void anEmptyAnswerIsAFailureThatStillCosts() throws Exception {
        worker.claude("""
                {"answer":"  ","answerCut":true,"tokensIn":1000,"tokensOut":8000,"failure":null,"detail":null}""");

        String done = sendAndWait();

        assertThat(JsonPath.<String>read(done, "$.failure")).isEqualTo("EMPTY");
        assertThat(JsonPath.<Double>read(done, "$.usd")).isEqualTo(0.082);
    }

    @Test
    void aWorkerThatDiesHalfwayLeavesTheCostUnknown() throws Exception {
        worker.claude(null);

        assertThat(JsonPath.<String>read(sendAndWait(), "$.failure")).isEqualTo("LOST");
        assertThat(worker.consulted()).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource(value = AiOutcome.class, names = {"OFFLINE", "TIMEOUT"})
    void anUnreachableOrSilentWorkerHasItsOwnReason(AiOutcome outcome) throws Exception {
        worker.failWith(outcome == AiOutcome.OFFLINE ? 503 : 504);

        assertThat(JsonPath.<String>read(sendAndWait(), "$.failure"))
                .isEqualTo(outcome == AiOutcome.OFFLINE ? "WORKER_OFF" : "TIMEOUT");
    }

    @Test
    void aReplyThatCannotBeReadIsAFailureToo() throws Exception {
        worker.claude("khong phai JSON");

        assertThat(JsonPath.<String>read(sendAndWait(), "$.failure")).isEqualTo("LOST");
    }

    // ---- Cac tran ----

    @Test
    void anOldPreviewMustBeBuiltAgain() throws Exception {
        long id = id(preview("zz"));
        ageDraft(id, Duration.ofMinutes(16));

        send(id, "[]").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CLAUDE_PREVIEW_EXPIRED"));

        assertThat(worker.consulted()).isEmpty();
    }

    @Test
    void aPreviewOfAFewMinutesIsStillGood() throws Exception {
        long id = id(preview("zz"));
        ageDraft(id, Duration.ofMinutes(14));

        send(id, "[]").andExpect(status().isAccepted());

        assertThat(finished(id)).contains("DONE");
    }

    /** Lan hong cung tinh, vi co the da mat tien. Lan cua hom truoc thi khong. */
    @Test
    void theEleventhSendOfTheDayIsRefused() throws Exception {
        for (int i = 0; i < 9; i++) {
            sentRow(Instant.now(), i % 2 == 0 ? "DONE" : "FAILED");
        }
        sentRow(Instant.now().minus(Duration.ofDays(1)), "DONE");
        api.get(PATH).andExpect(jsonPath("$.sendsLeft").value(1));
        sendAndWait();

        String preview = preview("zz-thứ mười một");
        assertThat(JsonPath.<Integer>read(preview, "$.sendsLeft")).isZero();
        send(id(preview), "[]").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLAUDE_DAILY_LIMIT"));

        assertThat(worker.consulted()).hasSize(1);
    }

    // ---- Lich su ----

    /** App hay worker tat giua chung thi dong van la SENDING; xem lai sau 5 phut phai thay da mat, khong doi mai. */
    @Test
    void aSendThatNeverCameBackIsClosedAfterFiveMinutes() throws Exception {
        long recent = sentRow(Instant.now().minus(Duration.ofMinutes(4)), "SENDING");
        long lost = sentRow(Instant.now().minus(Duration.ofMinutes(6)), "SENDING");

        api.get(PATH + "/" + recent).andExpect(jsonPath("$.status").value("SENDING"));
        api.get(PATH + "/" + lost).andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failure").value("LOST"));
    }

    @Test
    void theHistoryShowsTheNewestSendFirstAndCanBeDeleted() throws Exception {
        long older = sentRow(Instant.now().minus(Duration.ofHours(30)), "DONE");
        long newer = sentRow(Instant.now().minus(Duration.ofMinutes(1)), "FAILED");
        preview("zz-chưa gửi");

        String history = body(api.get(PATH).andExpect(status().isOk()));
        assertThat(JsonPath.<List<Integer>>read(history, "$.requests[*].id"))
                .containsExactly((int) newer, (int) older);

        api.delete(PATH + "/" + newer).andExpect(status().isNoContent());
        api.delete(PATH + "/" + newer).andExpect(status().isNotFound());
        api.get(PATH).andExpect(jsonPath("$.requests.length()").value(1));
    }

    /** Chu xoa lan dang doi: cau tra loi ve sau khong duoc tao lai dong do. */
    @Test
    void anAnswerForADeletedRequestIsDropped() throws Exception {
        worker.delay(Duration.ofMillis(300));
        long id = id(preview("zz"));
        send(id, "[]").andExpect(status().isAccepted());

        api.delete(PATH + "/" + id).andExpect(status().isNoContent());
        Thread.sleep(700);

        assertThat(worker.consulted()).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from ai.claude_request", Integer.class)).isZero();
    }

    // ---- Ham phu ----

    private String sendAndWait() throws Exception {
        long id = id(preview("zz-hỏi"));
        send(id, "[]").andExpect(status().isAccepted());
        return finished(id);
    }

    private ResultActions send(long id, String removedLines) throws Exception {
        return api.post(PATH + "/" + id + "/send", "{\"removedLines\":" + removedLines + "}");
    }

    private String finished(long id) throws Exception {
        Instant deadline = Instant.now().plus(PATIENCE);
        String body = body(api.get(PATH + "/" + id));
        while (JsonPath.<String>read(body, "$.status").equals("SENDING") && Instant.now().isBefore(deadline)) {
            Thread.sleep(20);
            body = body(api.get(PATH + "/" + id));
        }
        return body;
    }

    private String preview(String question) throws Exception {
        return body(api.post(PATH, """
                {"question":"%s","openTasks":false,"finishedTasks":false,"calendar":false,"taskDescriptions":false,
                 "rescheduleReasons":false,"eventDetails":false,"memoryIds":%s}""".formatted(question, memoryIds))
                .andExpect(status().isCreated()));
    }

    private void memory(String content) {
        memoryIds.add(memories.create(new MemoryCreateRequest(content, MemorySource.MANUAL)).id());
    }

    private void ageDraft(long id, Duration age) {
        jdbc.update("update ai.claude_request set created_at = ? where claude_request_id = ?",
                Timestamp.from(Instant.now().minus(age)), id);
    }

    private long sentRow(Instant sentAt, String status) {
        boolean open = status.equals("SENDING");
        return jdbc.queryForObject("""
                insert into ai.claude_request (question, context, status, failure, created_at, sent_at, finished_at)
                values ('zz', 'zz', ?, ?, ?, ?, ?) returning claude_request_id""", Long.class, status,
                status.equals("FAILED") ? "BUSY" : null, Timestamp.from(sentAt), Timestamp.from(sentAt),
                open ? null : Timestamp.from(sentAt));
    }

    private static long id(String body) {
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
