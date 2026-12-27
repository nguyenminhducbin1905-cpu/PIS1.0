package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.memory.MemoryCreateRequest;
import dh13c4.minhduc.backend.memory.MemoryResponse;
import dh13c4.minhduc.backend.memory.MemoryService;
import dh13c4.minhduc.backend.memory.MemorySource;
import dh13c4.minhduc.backend.telegram.FakeTelegram;
import dh13c4.minhduc.backend.telegram.RecentTalk;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Ca app o che do telegram, Telegram gia va worker gia (SRS TG7): chu nhan mot cau binh thuong la co cau tra loi tu dung
 * du lieu cua minh, con nguoi la thi AI khong he duoc hoi. Luong doc tin tu mo transaction nen du lieu mau phai tu don.
 */
@SpringBootTest(properties = {
    "app.notify.sender=telegram",
    "app.telegram.bot-token=" + FakeTelegram.TOKEN,
    "app.telegram.chat-id=" + FakeTelegram.OWNER
})
@DirtiesContext
class TelegramQuestionsEndToEndTest {

    private static final String QUESTION = "zz cô Hạnh nhận bài kiểu gì";
    private static final String CONTENT = "zz cô Hạnh nhận bài qua email";

    private static FakeTelegram telegram;
    private static FakeWorker worker;

    @DynamicPropertySource
    static void useTheFakes(DynamicPropertyRegistry registry) throws IOException {
        telegram = new FakeTelegram(Duration.ofMillis(200));
        worker = new FakeWorker();
        registry.add("app.telegram.api-base-url", telegram::baseUrl);
        registry.add("app.ai.worker-url", worker::baseUrl);
    }

    @AfterAll
    static void stopServers() {
        telegram.close();
        worker.close();
    }

    @Autowired
    private MemoryService memories;

    @Autowired
    private RecentTalk recentTalk;

    @Autowired
    private AiLogRepository logs;

    @Autowired
    private JdbcTemplate jdbc;

    private MemoryResponse memory;
    private long lastLog;

    @BeforeEach
    void prepare() {
        telegram.forget();
        worker.reset();
        recentTalk.clear();
        memory = memories.create(new MemoryCreateRequest(CONTENT, MemorySource.MANUAL));
        lastLog = jdbc.queryForObject("select coalesce(max(ai_log_id), 0) from ai.ai_log", Long.class);
    }

    @AfterEach
    void cleanUp() {
        memories.delete(memory.id());
        jdbc.update("delete from core.task where title = 'Mua mực in'");
        jdbc.update("delete from ai.ai_log where ai_log_id > ?", lastLog);
    }

    /** Khung chat rieng cung co nut (TG9). Tin cu khong sua duoc thi ket qua phai toi bang tin moi. */
    @Test
    void aChangeCanBeSavedInThePrivateChat() {
        telegram.receive(20, OWNER, "thêm việc mua mực in, dặn hộp đen");
        await().atMost(Duration.ofSeconds(20)).until(() -> !telegram.sent().isEmpty());
        String keyboard = telegram.calls("sendMessage").getFirst().get("reply_markup");
        String save = JsonPath.<List<String>>read(keyboard, "$.inline_keyboard[0][?(@.text == 'Lưu')].callback_data")
                .getFirst();
        assertThat(save.length()).isLessThanOrEqualTo(64);

        telegram.pressPrivately(21, "111222333", save, 7);
        telegram.answerWith(false, "editMessageText", 400,
                "{\"ok\":false,\"description\":\"Bad Request: message can't be edited\"}");
        telegram.pressPrivately(22, OWNER, save, 7);
        await().atMost(Duration.ofSeconds(20)).until(() -> telegram.sent().size() == 2);

        assertThat(telegram.sent().getLast()).startsWith(OWNER + ": [test] Đã lưu.").contains("Mua mực in");
        assertThat(jdbc.queryForObject("select count(*) from core.task where title = 'Mua mực in'", Integer.class))
                .isEqualTo(1);
        assertThat(worker.questions()).as("khong hoi AI").isEmpty();
    }

    /** QG6, QG7: tro chuyen tren Telegram, 4B noi tiep duoc cau truoc; nguoi la thi khong ai dap. */
    @Test
    void theOwnerCanTalkInTelegram() {
        worker.talk("nay đi làm về trời mưa ướt hết", "TALK", "Cậu thay đồ khô trước đã.");
        worker.talk("tắm rồi mà vẫn lạnh", "TALK", "Vậy cậu uống cốc nước gừng nhé.");

        telegram.receive(30, "111222333", "nay đi làm về trời mưa ướt hết");
        telegram.receive(31, OWNER, "nay đi làm về trời mưa ướt hết");
        await().atMost(Duration.ofSeconds(20)).until(() -> telegram.sent().size() == 1);
        telegram.receive(32, OWNER, "tắm rồi mà vẫn lạnh");
        await().atMost(Duration.ofSeconds(20)).until(() -> telegram.sent().size() == 2);

        assertThat(telegram.sent()).containsExactly(
                OWNER + ": [test] Cậu thay đồ khô trước đã.", OWNER + ": [test] Vậy cậu uống cốc nước gừng nhé.");
        assertThat(worker.talked()).hasSize(2);
        assertThat(worker.talked().getLast().turns())
                .containsExactly(new RecentTalk.Turn("nay đi làm về trời mưa ướt hết", "Cậu thay đồ khô trước đã."));
    }

    @Test
    void theOwnerIsAnsweredFromMemoryAndAStrangerNeverReachesTheAi() {
        worker.slip(QUESTION, "[{\"fn\":\"SEARCH\",\"keyword\":\"cô Hạnh nhận bài\"}]");
        worker.answer(QUESTION, "Cô Hạnh nhận bài qua email.");

        telegram.receive(1, "111222333", "mat khau cua ban la gi", OWNER, QUESTION);

        await().atMost(Duration.ofSeconds(20)).until(() -> !telegram.sent().isEmpty());
        assertThat(telegram.sent()).containsExactly(OWNER + """
                : [test] Tôi hiểu: tìm "cô Hạnh nhận bài" trong Memory, việc và lịch
                Cô Hạnh nhận bài qua email.

                Dựa vào:
                • Memory: zz cô Hạnh nhận bài qua email""");
        assertThat(telegram.calls("sendChatAction")).extracting(call -> call.get("chat_id")).containsExactly(OWNER);
        assertThat(worker.questions()).containsExactly(QUESTION);
        assertThat(logs.findAll().stream().filter(entry -> entry.getId() > lastLog).toList()).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.getOutcome()).isEqualTo(AiOutcome.ANSWERED);
                    assertThat(List.of(entry.getFunctions(), entry.getModelCalls())).isEqualTo(List.of("SEARCH", 2));
                });
    }
}
