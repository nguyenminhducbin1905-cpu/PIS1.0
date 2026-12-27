package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.telegram.RecentTalk;
import dh13c4.minhduc.backend.telegram.RecentTalk.Turn;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tro chuyen tren trang Tro ly tu dau toi cuoi (SRS QG6, QG7) voi worker gia va DB that pis_test: tra so truoc, 4B chi
 * dap khi so khong co gi, va dieu doc tu so khong bao gio toi 4B luc tro chuyen. Luat cua tung loai: TalkAnswersTest.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TalkTest {

    /** Thu Tu 14/07/2032, 03:00 UTC (10:00 gio Viet Nam). */
    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");

    private static FakeWorker worker;

    @TestConfiguration
    static class FixedClock {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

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
    private TaskRepository tasks;

    @Autowired
    private AiLogRepository logs;

    @Autowired
    private RecentTalk recentTalk;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;

    @BeforeEach
    void prepare() throws Exception {
        worker.reset();
        recentTalk.clear();
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
    }

    @Test
    void theOwnerCanTalkAndTheNextMessageKnowsWhatWasSaid() throws Exception {
        worker.talk("hôm nay tôi trượt môn rồi", "TALK", "Trượt thì học lại, cậu đừng tự trách.");
        worker.talk("thầy chấm gắt quá", "TALK", "Gắt vậy thì ai cũng nản, thưa cậu.");

        assertThat(text(ask("hôm nay tôi trượt môn rồi"))).isEqualTo("Trượt thì học lại, cậu đừng tự trách.");
        String second = ask("thầy chấm gắt quá");

        assertThat(text(second)).isEqualTo("Gắt vậy thì ai cũng nản, thưa cậu.");
        assertThat(JsonPath.<List<String>>read(second, "$.answers[*].understood")).isEmpty();
        assertThat(worker.talked()).containsExactly(
                new FakeWorker.Talked("hôm nay tôi trượt môn rồi", null, List.of(), "10:00, Thứ Tư, 14/07/2032"),
                new FakeWorker.Talked("thầy chấm gắt quá", null,
                        List.of(new Turn("hôm nay tôi trượt môn rồi", "Trượt thì học lại, cậu đừng tự trách.")),
                        "10:00, Thứ Tư, 14/07/2032"));
        AiLog entry = logs.findAll(Sort.by("id")).getLast();
        assertThat(entry.getFunctions()).isEqualTo("NONE+TALK");
        assertThat(entry.getModelCalls()).isEqualTo(2);
        assertThat(entry.getTokensIn()).isEqualTo(2000);
        assertThat(entry.getOutcome()).isEqualTo(AiOutcome.ANSWERED);
    }

    /** Loi chao ke viec con lai hom nay, nhung 4B chi duoc biet la hai ben da chao nhau. */
    @Test
    void whatWasReadFromTheBookNeverReachesTheModel() throws Exception {
        task("zz-nop-cv");
        worker.slip("trưa nay trời nóng ghê", "[{\"fn\":\"SEARCH\",\"keyword\":\"trời nóng\"}]");

        assertThat(text(ask("chào"))).contains("zz-nop-cv");
        ask("trưa nay trời nóng ghê");

        assertThat(worker.talked()).singleElement().satisfies(
                call -> assertThat(call.turns()).containsExactly(new Turn("chào", "Chào buổi sáng, cậu chủ.")));
    }

    @Test
    void aQuestionThatTheBookAnswersIsAnsweredTheSameWay() throws Exception {
        task("zz-nop-cv");
        worker.slip("mai có gì không", "[{\"fn\":\"AGENDA\"}]");

        String before = ask("mai có gì không");
        ask("mệt quá");
        String after = ask("mai có gì không");

        assertThat(after).isEqualTo(before).contains("lịch và việc có hạn");
        assertThat(worker.talked()).isEmpty();
        assertThat(logs.findAll(Sort.by("id")).getLast().getFunctions()).isEqualTo("AGENDA");
    }

    /** Hai y deu khong co trong so van la hai cau hoi, khong phai mot loi tro chuyen. */
    @Test
    void aQuestionAboutTwoThingsIsNotTalk() throws Exception {
        String question = "zz cô Hạnh thích hoa nào, zz thầy Long ở đâu";
        worker.talk(question, "TALK", "Tôi nghe đây.");
        worker.slip(question, "[{\"fn\":\"SEARCH\",\"keyword\":\"zz hoa\"},{\"fn\":\"SEARCH\",\"keyword\":\"zz nhà\"}]");

        String body = ask(question);

        assertThat(JsonPath.<List<String>>read(body, "$.answers[*].text"))
                .containsExactly(WorkAnswers.UNKNOWN, WorkAnswers.UNKNOWN);
        assertThat(worker.talked()).isEmpty();
    }

    /** Tin khong dau: 4B duoc xem ca ban co dau trong phieu. */
    @Test
    void aMessageWithoutMarksGoesWithItsRestatement() throws Exception {
        worker.need("troi lanh qua", "Trời lạnh quá.");
        worker.talk("troi lanh qua", "TALK", "Cậu quàng khăn vào nhé.");

        assertThat(text(ask("troi lanh qua"))).isEqualTo("Cậu quàng khăn vào nhé.");
        assertThat(worker.talked().getFirst().accented()).isEqualTo("Trời lạnh quá.");
    }

    @Test
    void whenTheModelStopsAfterTheSlipTheOldAnswerStaysAndTheLogSaysWhy() throws Exception {
        worker.failAnswersWith(504);

        assertThat(text(ask("trời lạnh quá"))).isEqualTo(WorkAnswers.UNKNOWN);
        AiLog entry = logs.findAll(Sort.by("id")).getLast();
        assertThat(entry.getOutcome()).isEqualTo(AiOutcome.TIMEOUT);
        assertThat(entry.getFunctions()).isEqualTo("NONE");
    }

    private void task(String title) {
        Task task = TaskTestData.task(null, null, TaskStatus.TODO, 0);
        task.setTitle(title);
        // Han som nhat cua hom nay, de loi chao goi dung ten viec nay.
        task.setDueAt(NOW.plusSeconds(60));
        tasks.saveAndFlush(task);
    }

    private String ask(String message) throws Exception {
        return api.post("/api/ai/chat", JsonMapper.builder().build().writeValueAsString(new ChatRequest(message)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String text(String body) {
        return JsonPath.read(body, "$.answers[0].text");
    }
}
