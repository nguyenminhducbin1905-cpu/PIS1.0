package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.GROUP;
import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.memory.MemoryCreateRequest;
import dh13c4.minhduc.backend.memory.MemoryService;
import dh13c4.minhduc.backend.memory.MemorySource;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.telegram.BotAnswer;
import dh13c4.minhduc.backend.telegram.FakeTelegram;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Hoi Claude trong nhom Telegram (SRS TG8), ca app chay voi Telegram gia va worker gia: Claude chi nhan dung ban chu
 * vua xem va vua dong y, bot Claude tra loi duoi cau hoi, va khong co tien nao mat khi chu chua dong y. Luong doc tin tu
 * mo transaction nen du lieu mau phai tu don.
 */
@SpringBootTest(properties = {
    "app.claude.enabled=true",
    "app.notify.sender=telegram",
    "app.telegram.bot-token=" + FakeTelegram.TOKEN,
    "app.telegram.chat-id=" + OWNER,
    "app.telegram.group-id=" + GROUP,
    "app.telegram.claude-bot-token=" + FakeTelegram.CLAUDE_TOKEN
})
@DirtiesContext
@ExtendWith(OutputCaptureExtension.class)
class TelegramClaudeTest {

    private static final Duration PATIENCE = Duration.ofSeconds(20);
    private static final String QUESTION = "zz xếp lại các việc khóa luận giúp tôi";
    private static final long QUESTION_ID = 40;
    private static final long PREVIEW_ID = 42;
    /** Dau cua cac truong khong bao gio duoc di qua Telegram (TG5). */
    private static final String SECRET = "MAT-";

    private static FakeTelegram telegram;
    private static FakeWorker worker;
    private static long nextUpdate = 1;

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
    private TelegramClaude claude;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private MemoryService memories;

    @Autowired
    private JdbcTemplate jdbc;

    private long thesis;
    private long memoryId;

    @BeforeEach
    void prepare() {
        worker.reset();
        telegram.forget();
        thesis = project("zz-Khóa luận");
        long trip = project("zz-Đi chơi");
        task(thesis, "zz-Viết chương 3", TaskStatus.TODO);
        task(thesis, "zz-Đề cương", TaskStatus.DONE);
        task(trip, "zz-Đặt xe", TaskStatus.TODO);
        CalendarEvent event = new CalendarEvent();
        event.setTitle("zz-Ca thực tập");
        event.setStartAt(Instant.now().plus(Duration.ofDays(1)));
        event.setEndAt(Instant.now().plus(Duration.ofDays(1)).plus(Duration.ofHours(2)));
        event.setLocation(SECRET + "dia diem");
        event.setDescription(SECRET + "mo ta");
        event.setReminderNote(SECRET + "loi dan");
        events.saveAndFlush(event);
        memoryId = memories.create(new MemoryCreateRequest(SECRET + "memory", MemorySource.MANUAL)).id();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from ai.claude_request");
        jdbc.update("delete from ai.ai_log");
        jdbc.update("delete from core.calendar_event where title like 'zz-%'");
        jdbc.update("delete from core.task where title like 'zz-%' or title = 'Mua giấy in'");
        jdbc.update("delete from core.project where name like 'zz-%'");
        memories.delete(memoryId);
    }

    // ---- Ca duong ----

    @Test
    void fromAQuestionInTheGroupToTheAnswerOfTheClaudeBot(CapturedOutput output) {
        worker.slip(QUESTION, "[{\"fn\":\"TASKS\",\"project\":\"zz-Khóa luận\"}]");
        worker.claude("""
                {"answer":"**Làm** zz-Viết chương 3 trước.","answerCut":false,"tokensIn":2000,"tokensOut":1500,
                 "failure":null,"detail":null}""");

        telegram.receiveInGroup(nextUpdate++, OWNER, QUESTION_ID, QUESTION);
        await().atMost(PATIENCE).until(() -> telegram.calls("sendMessage").size() == 1);
        Map<String, String> homeAnswer = telegram.calls("sendMessage").getFirst();
        assertThat(homeAnswer.get("text")).contains("zz-Viết chương 3");
        assertThat(homeAnswer.get("reply_parameters")).contains("\"message_id\":" + QUESTION_ID);
        assertThat(button(homeAnswer, "Hỏi Claude")).isEqualTo("ask:" + thesis);

        assertThat(press(button(homeAnswer, "Hỏi Claude"))).isNull();
        Map<String, String> preview = telegram.calls("sendRichMessage").getFirst();
        assertThat(preview.get("reply_parameters")).contains("\"message_id\":" + QUESTION_ID);
        assertThat(html(preview)).contains("Câu hỏi: " + QUESTION, "việc chưa xong của zz-Khóa luận",
                "Hôm nay còn 10 lượt", "0,08 USD");
        List<String> shown = folded(preview);
        assertThat(shown).anySatisfy(line -> assertThat(line).contains("zz-Viết chương 3"))
                .noneSatisfy(line -> assertThat(line).containsAnyOf("zz-Đặt xe", "zz-Đề cương", "zz-Ca thực tập"));
        String previewed = jdbc.queryForObject(
                "select context || E'\\n\\n' || question from ai.claude_request", String.class);
        assertThat(previewed.lines().filter(line -> !line.isBlank()).toList()).as("hien du tung dong").isEqualTo(shown);
        assertThat(worker.consulted()).as("moi xem truoc thi chua gui gi").isEmpty();
        assertThat(telegram.all()).as("bot Claude con im lang")
                .noneMatch(call -> call.byClaude() && call.method().startsWith("send"));

        assertThat(press(button(preview, "Gửi cho Claude"))).isNull();
        Map<String, String> end = finalMessage("Claude đã trả lời");

        assertThat(worker.consulted()).extracting(FakeWorker.Consulted::content)
                .as("Claude nhan dung ban chu vua xem").containsExactly(previewed);
        Map<String, String> answer = telegram.calls(true, "sendRichMessage").getFirst();
        assertThat(answer).containsEntry("chat_id", GROUP);
        assertThat(answer.get("reply_parameters")).contains("\"message_id\":" + QUESTION_ID);
        assertThat(JsonPath.<String>read(answer.get("rich_message"), "$.markdown"))
                .isEqualTo("[test]\n\n**Làm** zz-Viết chương 3 trước.");
        assertThat(end).containsEntry("message_id", Long.toString(PREVIEW_ID));
        assertThat(html(end)).contains("Lần này tốn 0,019 USD (2.000 token vào, 1.500 token ra). Hôm nay còn 9 lượt.");
        assertThat(folded(end)).as("van xem lai duoc da gui gi").isEqualTo(shown);
        assertThat(JsonPath.<List<Object>>read(end.get("reply_markup"), "$.inline_keyboard")).isEmpty();
        assertThat(telegram.calls(true, "sendChatAction")).isNotEmpty();
        assertThat(output).doesNotContain("khóa luận giúp tôi").doesNotContain("zz-Viết chương 3")
                .doesNotContain("BBclaude").doesNotContain("AAHsecret");
    }

    // ---- Goi bang loi (TG10) va ban nhap thay doi (TG9) ----

    @Test
    void callingClaudeByNameOnlyShowsThePreview() {
        telegram.receiveInGroup(nextUpdate++, OWNER, QUESTION_ID, "hỏi Claude: " + QUESTION);
        await().atMost(PATIENCE).until(() -> !telegram.calls("sendRichMessage").isEmpty());

        Map<String, String> preview = telegram.calls("sendRichMessage").getFirst();
        assertThat(html(preview)).contains("Câu hỏi: " + QUESTION);
        assertThat(preview.get("reply_parameters")).contains("\"message_id\":" + QUESTION_ID);
        assertThat(labels(preview)).contains("☐ Việc chưa xong", "Gửi cho Claude", "Hủy");
        assertThat(worker.questions()).as("khong hoi AI trong nha").isEmpty();
        assertThat(worker.consulted()).as("goi ten chua phai la gui").isEmpty();
        assertThat(telegram.all()).noneMatch(call -> call.byClaude() && call.method().startsWith("send"));

        press(button(preview, "Gửi cho Claude"));
        finalMessage("Claude đã trả lời");
        assertThat(worker.consulted()).singleElement()
                .satisfies(sent -> assertThat(sent.content()).endsWith("\n\n" + QUESTION).doesNotContain("hỏi Claude"));
    }

    @Test
    void onlyPisAnswersWhenHeAsksWhoIsThere() {
        telegram.receiveInGroup(nextUpdate++, OWNER, QUESTION_ID, "có ai ở đây không");
        telegram.receiveInGroup(nextUpdate++, OWNER, QUESTION_ID + 1, "Claude ơi");
        await().atMost(PATIENCE).until(() -> telegram.calls("sendMessage").size() == 2);

        assertThat(telegram.calls("sendMessage").getFirst().get("text")).contains("AI PIS đây");
        assertThat(telegram.calls("sendMessage").getLast().get("text")).contains("Claude chỉ lên tiếng khi cậu gọi");
        assertThat(telegram.calls("sendMessage")).noneMatch(message -> message.containsKey("reply_markup"));
        assertThat(telegram.calls("sendRichMessage")).isEmpty();
        assertThat(telegram.all()).noneMatch(call -> call.byClaude() && call.method().startsWith("send"));
        assertThat(worker.consulted()).isEmpty();
    }

    @Test
    void aChangeInTheGroupIsWrittenOnlyWhenTheOwnerPressesSave() {
        telegram.receiveInGroup(nextUpdate++, OWNER, QUESTION_ID, "thêm việc mua giấy in, dặn khổ A4");
        await().atMost(PATIENCE).until(() -> !telegram.calls("sendMessage").isEmpty());
        Map<String, String> draft = telegram.calls("sendMessage").getFirst();
        assertThat(labels(draft)).as("khong co nut Hoi Claude").containsExactly("Lưu", "Hủy");

        telegram.press(nextUpdate++, "111222333", button(draft, "Lưu"), PREVIEW_ID, QUESTION_ID, "x");
        press("khong-co-nut-nay");
        assertThat(added()).as("nguoi la bam").isZero();

        press(button(draft, "Lưu"));
        assertThat(added()).isEqualTo(1);
        assertThat(lastChange()).containsEntry("chat_id", GROUP).containsEntry("message_id", Long.toString(PREVIEW_ID))
                .doesNotContainKey("reply_markup");
        assertThat(lastChange().get("text")).startsWith("[test] Đã lưu.").contains("Lời dặn: khổ A4");

        telegram.answerWith(false, "editMessageText", 400,
                "{\"ok\":false,\"description\":\"Bad Request: message is not modified\"}");
        press(button(draft, "Lưu"));
        assertThat(added()).as("bam hai lan van mot viec").isEqualTo(1);
        assertThat(telegram.calls("sendMessage")).as("va khong them tin nao").hasSize(1);
    }

    private int added() {
        return jdbc.queryForObject("select count(*) from core.task where title = 'Mua giấy in'", Integer.class);
    }

    // ---- Xem truoc ----

    @Test
    void theButtonsOpenAndCloseOneKindOfDataAtATime() {
        press("ask:");
        Map<String, String> first = telegram.calls("sendRichMessage").getFirst();
        assertThat(labels(first)).containsExactly(
                "☐ Việc chưa xong", "☐ Việc đã xong", "☐ Lịch sắp tới", "Gửi cho Claude", "Hủy");
        assertThat(html(first)).contains("Kèm theo: chỉ ngày hôm nay.");
        assertThat(folded(first)).hasSize(2).last().isEqualTo(QUESTION);

        press(button(first, "☐ Việc đã xong"));
        Map<String, String> second = lastChange();
        assertThat(labels(second)).startsWith("☐ Việc chưa xong", "☑ Việc đã xong", "☐ Lịch sắp tới");
        assertThat(html(second)).contains("Kèm theo: việc đã xong trong 60 ngày qua của mọi Project.");
        assertThat(String.join("\n", folded(second)))
                .contains("zz-Đề cương").doesNotContain("zz-Viết", "zz-Đặt", "zz-Ca");

        press(button(second, "☐ Việc chưa xong"));
        press(button(lastChange(), "☐ Lịch sắp tới"));
        Map<String, String> everything = lastChange();
        assertThat(labels(everything)).startsWith("☑ Việc chưa xong", "☑ Việc đã xong", "☑ Lịch sắp tới");
        assertThat(String.join("\n", folded(everything)))
                .contains("zz-Đề cương", "zz-Viết chương 3", "zz-Đặt xe", "zz-Ca thực tập");

        press(button(everything, "☑ Việc đã xong"));
        assertThat(labels(lastChange())).startsWith("☑ Việc chưa xong", "☐ Việc đã xong", "☑ Lịch sắp tới");
        assertThat(String.join("\n", folded(lastChange()))).doesNotContain("zz-Đề cương");
        assertThat(worker.consulted()).isEmpty();
    }

    /** Tin nam tren may chu cua Telegram: mo het nut o day van khong co mo ta, dia diem hay Memory (TG5). */
    @Test
    void descriptionsPlacesAndMemoryNeverPassThroughTelegram() {
        press("ask:" + thesis);
        press(button(telegram.calls("sendRichMessage").getFirst(), "☐ Việc đã xong"));
        press(button(lastChange(), "☐ Lịch sắp tới"));
        press(button(lastChange(), "Gửi cho Claude"));
        finalMessage("Claude đã trả lời");

        assertThat(worker.consulted().getFirst().content()).contains("zz-Ca thực tập").doesNotContain(SECRET);
        assertThat(telegram.all().toString()).doesNotContain(SECRET);
    }

    @Test
    void cancellingThrowsThePreviewAway() {
        press("ask:");
        Map<String, String> preview = telegram.calls("sendRichMessage").getFirst();

        assertThat(press(button(preview, "Hủy"))).isNull();
        assertThat(html(lastChange())).contains("Đã hủy, Claude không nhận được gì.").doesNotContain("<details>");
        assertThat(jdbc.queryForObject("select count(*) from ai.claude_request", Integer.class)).isZero();

        assertThat(press(button(preview, "Gửi cho Claude"))).startsWith("Bản xem trước này không còn");
        assertThat(press(button(preview, "☐ Lịch sắp tới"))).startsWith("Bản xem trước này không còn");
        assertThat(press(button(preview, "Hủy"))).startsWith("Bản xem trước này không còn");
        assertThat(worker.consulted()).isEmpty();
    }

    /** Moi luc chi co mot ban xem truoc: hoi cau khac thi nut cua ban cu het tac dung, khong gui nham duoc. */
    @Test
    void anOlderPreviewCannotBeSentOnceThereIsANewerOne() {
        press("ask:");
        Map<String, String> older = telegram.calls("sendRichMessage").getFirst();
        press("ask:" + thesis);

        assertThat(press(button(older, "Gửi cho Claude"))).startsWith("Bản xem trước này không còn");

        assertThat(worker.consulted()).isEmpty();
    }

    /** Chu xoa cau hoi, hoac sua no thanh cau dai hon muc Claude nhan, sau khi bot da tra loi. */
    @Test
    void ifTheQuestionIsGoneHeIsAskedToSendItAgain() {
        assertThat(press("ask:", null)).contains("Cậu nhắn lại câu đó");
        assertThat(press("ask:", "a".repeat(2001))).contains("Cậu nhắn lại câu đó", "2.000 ký tự");

        assertThat(telegram.calls("sendRichMessage")).isEmpty();
        assertThat(press("ask:", "a".repeat(2000))).isNull();
    }

    @Test
    void onlyAnAiAnswerToAQuestionClaudeCanTakeHasTheButton() {
        assertThat(claude.under("a".repeat(2000), new BotAnswer("x", true, null))).hasSize(1);
        assertThat(claude.under("a".repeat(2001), new BotAnswer("x", true, null))).isEmpty();
        assertThat(claude.under(null, new BotAnswer("x", false, null))).as("lenh va cau xa giao").isEmpty();
    }

    // ---- Gui ----

    @Test
    void ifTheClaudeBotIsNotInTheGroupNothingIsSent() {
        telegram.answerWith(true, "sendChatAction", 400,
                "{\"ok\":false,\"description\":\"Bad Request: chat not found\"}");
        press("ask:");
        Map<String, String> preview = telegram.calls("sendRichMessage").getFirst();

        assertThat(press(button(preview, "Gửi cho Claude"))).contains("tôi chưa gửi gì");
        assertThat(worker.consulted()).isEmpty();

        telegram.forget();
        assertThat(press(button(preview, "Gửi cho Claude"))).as("them bot vao roi thi gui duoc").isNull();
        finalMessage("Claude đã trả lời");
        assertThat(worker.consulted()).hasSize(1);
    }

    @Test
    void pressingSendTwiceAsksClaudeOnce() {
        worker.delay(Duration.ofMillis(700));
        press("ask:");
        String send = button(telegram.calls("sendRichMessage").getFirst(), "Gửi cho Claude");

        assertThat(press(send)).isNull();
        assertThat(press(send)).isEqualTo("Bản này đã gửi rồi.");
        finalMessage("Claude đã trả lời");
        assertThat(press(send)).isEqualTo("Bản này đã gửi rồi.");

        assertThat(worker.consulted()).hasSize(1);
        assertThat(telegram.calls(true, "sendRichMessage")).hasSize(1);
    }

    /** Nut con sot lai tren may khac: huy mot lan da gui la mat cau tra loi da tra tien. */
    @Test
    void aSentRequestCannotBeCancelledOrOpenedAgain() {
        press("ask:");
        Map<String, String> preview = telegram.calls("sendRichMessage").getFirst();
        press(button(preview, "Gửi cho Claude"));
        finalMessage("Claude đã trả lời");

        assertThat(press(button(preview, "Hủy"))).startsWith("Bản xem trước này không còn");
        assertThat(press(button(preview, "☐ Lịch sắp tới"))).startsWith("Bản xem trước này không còn");

        assertThat(jdbc.queryForObject("select answer from ai.claude_request", String.class))
                .isEqualTo("Làm việc A trước.");
    }

    @Test
    void otherMessagesAreAnsweredWhileClaudeIsWriting() {
        worker.delay(Duration.ofSeconds(2));
        askAndSend();

        telegram.receiveInGroup(nextUpdate++, OWNER, 60, "/tre");
        await().atMost(PATIENCE).until(() -> !telegram.calls("sendMessage").isEmpty());

        assertThat(telegram.calls(true, "sendRichMessage")).as("Claude con dang viet").isEmpty();
        finalMessage("Claude đã trả lời");
    }

    @Test
    void anOldPreviewMustBeSeenAgain() {
        press("ask:");
        Map<String, String> preview = telegram.calls("sendRichMessage").getFirst();
        jdbc.update("update ai.claude_request set created_at = ?",
                Timestamp.from(Instant.now().minus(Duration.ofMinutes(16))));

        assertThat(press(button(preview, "Gửi cho Claude"))).contains("quá 15 phút");
        assertThat(worker.consulted()).isEmpty();

        press(button(preview, "☐ Lịch sắp tới"));
        assertThat(press(button(lastChange(), "Gửi cho Claude"))).as("ban moi thi gui duoc").isNull();
        finalMessage("Claude đã trả lời");
    }

    @Test
    void whenTheDayIsUsedUpThereIsNoSendButton() {
        press("ask:");
        Map<String, String> before = telegram.calls("sendRichMessage").getFirst();
        for (int i = 0; i < 10; i++) {
            jdbc.update("""
                    insert into ai.claude_request (question, context, status, failure, created_at, sent_at, finished_at)
                    values ('zz', 'zz', 'FAILED', 'BUSY', now(), now(), now())""");
        }

        assertThat(press(button(before, "Gửi cho Claude")))
                .isEqualTo("Hôm nay đã hết lượt hỏi Claude. Mai cậu hỏi tiếp.");
        press("ask:");

        Map<String, String> after = telegram.calls("sendRichMessage").getLast();
        assertThat(labels(after)).doesNotContain("Gửi cho Claude").contains("Hủy");
        assertThat(html(after)).contains("Hôm nay đã hết lượt hỏi Claude.");
        assertThat(worker.consulted()).isEmpty();
    }

    // ---- Khi khong tron ven ----

    @Test
    void aFailureIsExplainedInTheGroupAndTheClaudeBotStaysSilent() {
        worker.claude("""
                {"answer":"","answerCut":false,"tokensIn":0,"tokensOut":0,"failure":"REJECTED",
                 "detail":"Your credit balance is too low"}""");

        askAndSend();
        String end = html(finalMessage("Claude chưa trả lời được"));

        assertThat(end).contains("Claude từ chối lần gửi này", "Claude ghi: \"Your credit balance is too low\"",
                "Hôm nay còn 9 lượt.").doesNotContain("Lần này tốn");
        assertThat(telegram.calls(true, "sendRichMessage")).isEmpty();
    }

    @Test
    void anAnswerCutShortIsMarked() {
        worker.claude("""
                {"answer":"Dở dang","answerCut":true,"tokensIn":10,"tokensOut":8000,"failure":null,"detail":null}""");

        askAndSend();

        assertThat(html(finalMessage("Claude đã trả lời"))).contains("Câu trả lời bị cắt", "8.000 token ra");
    }

    /** Cau tra loi da mat tien: mang chap chon thi thu lai, khong dang duoc nua thi chi cho xem lai tren web. */
    @Test
    void anAnswerThatCannotBePostedIsStillKept(CapturedOutput output) {
        telegram.answerWith(true, "sendRichMessage", 502, "");

        askAndSend();
        String end = html(finalMessage("Claude đã trả lời"));

        assertThat(telegram.calls(true, "sendRichMessage")).hasSize(3);
        assertThat(end).contains("Câu trả lời vẫn được giữ ở trang Trợ lý", "Lần này tốn 0,019 USD");
        assertThat(jdbc.queryForObject("select answer from ai.claude_request", String.class))
                .isEqualTo("Làm việc A trước.");
        assertThat(output).contains("Chua dang duoc ket qua hoi Claude").doesNotContain("Làm việc A");
    }

    @Test
    void aShortNetworkErrorDoesNotLoseTheAnswer() {
        telegram.answerWith(true, "sendRichMessage", 429,
                "{\"ok\":false,\"error_code\":429,\"parameters\":{\"retry_after\":1}}");
        askAndSend();
        await().atMost(PATIENCE).until(() -> !telegram.calls(true, "sendRichMessage").isEmpty());
        telegram.answerWith(true, "sendRichMessage", 200, "{\"ok\":true,\"result\":true}");

        assertThat(html(finalMessage("Claude đã trả lời"))).doesNotContain("trang Trợ lý");
    }

    // ---- Ham phu ----

    private void askAndSend() {
        press("ask:");
        assertThat(press(button(telegram.calls("sendRichMessage").getLast(), "Gửi cho Claude"))).isNull();
    }

    private String press(String data) {
        return press(data, QUESTION);
    }

    /** Chu bam mot nut; tra ve cau bao hien tren man hinh, null la khong co. */
    private String press(String data, String question) {
        int before = telegram.calls("answerCallbackQuery").size();
        telegram.press(nextUpdate++, OWNER, data, PREVIEW_ID, QUESTION_ID, question);
        await().atMost(PATIENCE).until(() -> telegram.calls("answerCallbackQuery").size() > before);
        return telegram.calls("answerCallbackQuery").getLast().get("text");
    }

    private Map<String, String> finalMessage(String title) {
        await().atMost(PATIENCE).until(() -> !telegram.calls("editMessageText").isEmpty()
                && html(lastChange()).contains("<b>[test] " + title + "</b>"));
        return lastChange();
    }

    private static Map<String, String> lastChange() {
        return telegram.calls("editMessageText").getLast();
    }

    private static String html(Map<String, String> message) {
        return JsonPath.read(message.get("rich_message"), "$.html");
    }

    /** Cac dong trong phan gap, dung nhu chu doc duoc. */
    private static List<String> folded(Map<String, String> message) {
        String html = html(message);
        String inside = html.substring(html.indexOf("</summary>") + "</summary>".length(), html.indexOf("</details>"));
        return Arrays.stream(inside.split("</p>"))
                .map(line -> line.substring("<p>".length()).replace("&nbsp;", " ")
                        .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&"))
                .toList();
    }

    private static List<String> labels(Map<String, String> message) {
        return JsonPath.read(message.get("reply_markup"), "$.inline_keyboard[*][*].text");
    }

    private static String button(Map<String, String> message, String label) {
        List<String> found = JsonPath.read(
                message.get("reply_markup"), "$.inline_keyboard[*][?(@.text == '" + label + "')].callback_data");
        assertThat(found).as(label).hasSize(1);
        return found.getFirst();
    }

    private long project(String name) {
        Project project = new Project();
        project.setName(name);
        project.setDescription(SECRET + "du an");
        project.setStatus(WorkStatus.ACTIVE);
        return projects.saveAndFlush(project).getId();
    }

    private void task(long projectId, String title, TaskStatus status) {
        Task task = TaskTestData.task(projectId, null, status, 0);
        task.setTitle(title);
        task.setDescription(SECRET + "mo ta");
        task.setReminderNote(SECRET + "loi dan");
        tasks.saveAndFlush(task);
    }
}
