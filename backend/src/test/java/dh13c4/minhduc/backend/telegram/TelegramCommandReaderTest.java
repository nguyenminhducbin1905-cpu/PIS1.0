package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.GROUP;
import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Vong doc tin Telegram (SRS TG2 den TG8) qua Telegram gia tren localhost: ai duoc tra loi, tin nao, va khi loi. */
@ExtendWith(OutputCaptureExtension.class)
class TelegramCommandReaderTest {

    private static final String STRANGER = "111222333";

    private FakeTelegram telegram;

    @BeforeEach
    void startServer() throws IOException {
        telegram = new FakeTelegram(Duration.ofMillis(20));
    }

    @AfterEach
    void stopServer() {
        telegram.close();
    }

    private TelegramCommandReader reader(Supplier<String> ownerChatId, Function<TelegramAsk, String> answers) {
        return reader(ownerChatId, ask -> BotAnswer.withoutAi(answers.apply(ask)), "", "");
    }

    private TelegramCommandReader reader(
            Supplier<String> ownerChatId, TelegramCommandReader.Desk desk, String groupId, String claudeToken) {
        TelegramApi api = new TelegramApi(telegram.baseUrl(), FakeTelegram.TOKEN);
        InstanceName instance = new InstanceName("server");
        TelegramNotificationSender sender = new TelegramNotificationSender(api, () -> OWNER, instance);
        TelegramGroup group = new TelegramGroup(
                sender, instance, groupId, claudeToken, FakeTelegram.TOKEN, OWNER, telegram.baseUrl());
        return new TelegramCommandReader(api, sender, group, ownerChatId, desk);
    }

    private TelegramCommandReader inGroup(TelegramCommandReader.Desk desk) {
        return reader(() -> OWNER, desk, GROUP, FakeTelegram.CLAUDE_TOKEN);
    }

    private TelegramCommandReader reader() {
        return reader(() -> OWNER, ask -> "du lieu " + ask.name());
    }

    @Test
    void theOwnerGetsAnAnswer() {
        telegram.receive(10, OWNER, "/homnay", OWNER, "/tre");

        assertThat(reader().poll()).isZero();

        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu /homnay", OWNER + ": du lieu /tre");
    }

    @Test
    void aStrangerGetsNothingAndIsLoggedWithoutTheText(CapturedOutput output) {
        telegram.receive(10, STRANGER, "/homnay", STRANGER, "mat khau la gi", OWNER, "/tuan");

        reader().poll();

        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu /tuan");
        assertThat(output).containsOnlyOnce(STRANGER).doesNotContain("mat khau").doesNotContain(OWNER);
    }

    @Test
    void withoutAnOwnerNobodyIsAnswered(CapturedOutput output) {
        telegram.receive(10, OWNER, "/homnay");

        assertThat(reader(() -> null, ask -> "du lieu").poll()).as("khong tinh la loi").isZero();

        assertThat(telegram.sent()).isEmpty();
        assertThat(telegram.calls("setMyCommands")).isEmpty();
        assertThat(output).doesNotContain("Loi noi bo");
    }

    @Test
    void smallTalkQuestionsAndMistypedCommandsAreAnsweredToo() {
        telegram.receive(10, OWNER, "Chào PIS", OWNER, "/homnay mai", OWNER, "thời tiết sao");

        reader().poll();

        assertThat(telegram.sent()).containsExactly(
                OWNER + ": du lieu GREETING", OWNER + ": du lieu (khong hieu)", OWNER + ": du lieu (cau hoi)");
    }

    @Test
    void onlyAQuestionShowsThatTheBotIsTyping() {
        List<Integer> typingBeforeEachAnswer = new ArrayList<>();
        TelegramCommandReader reader = reader(() -> OWNER, ask -> {
            typingBeforeEachAnswer.add(telegram.calls("sendChatAction").size());
            return "du lieu";
        });
        telegram.receive(10, OWNER, "/homnay", OWNER, "chào", OWNER, "/tuna", OWNER, "mai có gì không");

        reader.poll();

        assertThat(typingBeforeEachAnswer).containsExactly(0, 0, 0, 1);
        assertThat(telegram.calls("sendChatAction")).containsExactly(Map.of("chat_id", OWNER, "action", "typing"));
    }

    @Test
    void everyDifferentQuestionIsAnsweredAndNoneReachesTheLog(CapturedOutput output) {
        TelegramCommandReader reader = reader(() -> OWNER, TelegramAsk::question);
        telegram.receive(10, OWNER, "mat khau wifi la gi", OWNER, "mai co gi", OWNER, " mat khau wifi la gi ");

        reader.poll();

        assertThat(telegram.sent()).containsExactly(OWNER + ": mat khau wifi la gi", OWNER + ": mai co gi");
        assertThat(output).contains("Da tra loi tin Telegram (cau hoi)").doesNotContain("wifi").doesNotContain("mai co");
    }

    @Test
    void theSameAskInOneBatchIsAnsweredOnce() {
        telegram.receive(
                10, OWNER, "/homnay", OWNER, "chào", OWNER, "/homnay", OWNER, "/HOMNAY", OWNER, "xin chào nhé");

        reader().poll();

        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu /homnay", OWNER + ": du lieu GREETING");
    }

    @Test
    void everyMessageIsReadOnceEvenWhenTelegramRestartsItsNumbers() {
        TelegramCommandReader reader = reader();
        telegram.receive(500, OWNER, "/homnay", OWNER, "/tre");
        reader.poll();
        telegram.receive(42, OWNER, "/tuan");
        reader.poll();
        reader.poll();

        assertThat(telegram.calls("getUpdates")).extracting(params -> params.get("offset"))
                .containsExactly("0", "502", "43");
        assertThat(telegram.calls("getUpdates").getFirst())
                .containsEntry("timeout", "30").containsEntry("allowed_updates", "[\"message\",\"callback_query\"]");
        assertThat(telegram.sent()).hasSize(3);
    }

    @Test
    void whenTheDatabaseIsDownTheMessagesAreReadAgainLater(CapturedOutput output) {
        boolean[] down = {true};
        TelegramCommandReader reader = reader(
                () -> {
                    if (down[0]) {
                        throw new IllegalStateException("CSDL dang tat");
                    }
                    return OWNER;
                },
                ask -> "du lieu " + ask.name());

        telegram.receive(10, OWNER, "/homnay");
        assertThat(reader.poll()).isEqualTo(TelegramCommandReader.FIRST_RETRY);
        down[0] = false;
        telegram.receive(10, OWNER, "/homnay");
        assertThat(reader.poll()).isZero();

        assertThat(telegram.calls("getUpdates")).extracting(params -> params.get("offset")).containsExactly("0", "0");
        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu /homnay");
        assertThat(output).contains("Da doc lai duoc lenh Telegram");
    }

    @Test
    void anErrorWhileReadingDataIsToldToTheOwnerAndDoesNotStopTheReader() {
        TelegramCommandReader reader = reader(() -> OWNER, ask -> {
            if (ask.command() == TelegramCommand.TODAY) {
                throw new IllegalStateException("loi thu");
            }
            return "du lieu " + ask.name();
        });
        telegram.receive(10, OWNER, "/homnay", OWNER, "/tre");

        assertThat(reader.poll()).isZero();

        assertThat(telegram.sent())
                .containsExactly(OWNER + ": " + ButlerMessages.FAILED, OWNER + ": du lieu /tre");
    }

    @Test
    void errorsWaitLongerEachTimeAndAreLoggedOnce(CapturedOutput output) {
        TelegramCommandReader reader = reader();
        String conflict = "{\"ok\":false,\"description\":\"Conflict: terminated by other getUpdates\"}";
        for (int i = 0; i < 9; i++) {
            telegram.fail(409, conflict);
        }

        List<Long> waits = IntStream.range(0, 9).mapToObj(i -> reader.poll().toSeconds()).toList();

        assertThat(waits).containsExactly(5L, 10L, 20L, 40L, 80L, 160L, 300L, 300L, 300L);
        assertThat(output).containsOnlyOnce("Telegram 409: Conflict: terminated by other getUpdates");
        assertThat(reader.poll()).isZero();
        telegram.fail(502, "");
        assertThat(reader.poll()).isEqualTo(TelegramCommandReader.FIRST_RETRY);
    }

    @Test
    void telegramCanAskForALongerWait() {
        telegram.fail(429, "{\"ok\":false,\"error_code\":429,\"parameters\":{\"retry_after\":35}}");

        assertThat(reader().poll()).isEqualTo(Duration.ofSeconds(35));
    }

    @Test
    void theMenuIsSetOnceForTheOwnersChatOnly() {
        TelegramCommandReader reader = reader();
        telegram.fail(502, "");
        reader.poll();
        assertThat(telegram.calls("setMyCommands")).isEmpty();
        reader.poll();
        reader.poll();

        assertThat(telegram.calls("setMyCommands")).singleElement().satisfies(params -> {
            assertThat(params).containsEntry("commands", TelegramJson.menu());
            assertThat(params).containsEntry("scope", TelegramJson.chatScope(OWNER));
        });
    }

    // ---- Trong nhom co bot Claude (TG8) ----

    /** Ghi lai chu hoi gi, bam gi, va dat mot nut duoi moi cau tra loi. */
    private static final class RecordingDesk implements TelegramCommandReader.Desk {

        private final List<String> seen = new ArrayList<>();

        @Override
        public BotAnswer answer(TelegramAsk ask) {
            seen.add("hoi " + ask.name());
            return new BotAnswer("du lieu " + ask.name(), true, 7L);
        }

        @Override
        public List<List<Button>> under(String question, BotAnswer answer) {
            return List.of(List.of(new Button("Nut", question + ":" + answer.projectId())));
        }

        @Override
        public String pressed(Press press) {
            seen.add("bam " + press.data() + " duoi " + press.question());
            return press.data().equals("het") ? "Hết lượt" : null;
        }
    }

    @Test
    void inTheGroupTheAnswerIsUnderTheQuestionWithItsButtons() {
        RecordingDesk desk = new RecordingDesk();
        telegram.receiveInGroup(10, OWNER, 55, "mai có gì không");

        inGroup(desk).poll();

        assertThat(telegram.calls("sendChatAction")).containsExactly(Map.of("chat_id", GROUP, "action", "typing"));
        assertThat(telegram.calls("sendMessage")).containsExactly(Map.of(
                "chat_id", GROUP,
                "text", "du lieu (cau hoi)",
                "reply_parameters", TelegramJson.replyTo(55),
                "reply_markup", TelegramJson.keyboard(List.of(List.of(new Button("Nut", "mai có gì không:7"))))));
    }

    @Test
    void thePrivateChatStaysAsItWasWithoutButtons() {
        telegram.receive(10, OWNER, "mai có gì không");

        inGroup(new RecordingDesk()).poll();

        assertThat(telegram.calls("sendMessage"))
                .containsExactly(Map.of("chat_id", OWNER, "text", "du lieu (cau hoi)"));
    }

    /** Ca hai o cung nhom voi chu, nhung chi chu duoc tra loi, va chi nut cua chu bam moi co tac dung. */
    @Test
    void someoneElseInTheGroupCannotAskOrPress(CapturedOutput output) {
        RecordingDesk desk = new RecordingDesk();
        TelegramCommandReader reader = inGroup(desk);
        telegram.receiveInGroup(10, STRANGER, 55, "mat khau la gi");
        reader.poll();
        telegram.press(11, STRANGER, "send:4", 56, 55, "mai có gì");
        reader.poll();

        assertThat(desk.seen).isEmpty();
        assertThat(telegram.calls("sendMessage")).isEmpty();
        assertThat(telegram.calls("answerCallbackQuery")).isEmpty();
        assertThat(output).contains("chat_id la: [" + STRANGER + "]").doesNotContain("mat khau");
    }

    /** Mot nhom khac ma chu cung o trong do: khong tra loi, vi nguoi trong nhom do se doc duoc. */
    @Test
    void theOwnerInAnotherGroupIsNotAnswered(CapturedOutput output) {
        RecordingDesk desk = new RecordingDesk();
        TelegramCommandReader reader = reader(() -> OWNER, desk, "-1009999999999", FakeTelegram.CLAUDE_TOKEN);
        telegram.receiveInGroup(10, OWNER, 55, "mai có gì không");
        reader.poll();
        telegram.press(11, OWNER, "send:4", 56, 55, "mai có gì");
        reader.poll();

        assertThat(desk.seen).isEmpty();
        assertThat(output).as("so cua nhom, de chu chep vao APP_TELEGRAM_GROUP_ID")
                .contains("chat_id la: [" + GROUP + "]");
    }

    @Test
    void withoutAGroupNoGroupIsAnswered() {
        RecordingDesk desk = new RecordingDesk();
        TelegramCommandReader reader = reader(() -> OWNER, desk, "", "");
        telegram.receiveInGroup(10, OWNER, 55, "mai có gì không");
        reader.poll();

        assertThat(desk.seen).isEmpty();
        assertThat(telegram.calls(true, "getChat")).as("khong co bot Claude thi khong goi no").isEmpty();
    }

    @Test
    void whatTelegramItselfSaysInTheGroupIsNotAQuestion() {
        RecordingDesk desk = new RecordingDesk();
        telegram.receiveInGroup(10, OWNER, 55, null);

        inGroup(desk).poll();

        assertThat(desk.seen).isEmpty();
    }

    @Test
    void aPressIsDoneThenReportedAndMayShowANotice() {
        RecordingDesk desk = new RecordingDesk();
        TelegramCommandReader reader = inGroup(desk);
        telegram.press(10, OWNER, "ask:7", 56, 55, "mai có gì");
        reader.poll();
        telegram.press(11, OWNER, "het", 57, 55, null);
        reader.poll();

        assertThat(desk.seen).containsExactly("bam ask:7 duoi mai có gì", "bam het duoi null");
        assertThat(telegram.calls("answerCallbackQuery")).containsExactly(
                Map.of("callback_query_id", "bam-10"),
                Map.of("callback_query_id", "bam-11", "text", "Hết lượt", "show_alert", "true"));
    }

    @Test
    void anErrorWhileHandlingAPressIsToldToTheOwner(CapturedOutput output) {
        TelegramCommandReader reader = inGroup(new TelegramCommandReader.Desk() {
            @Override
            public BotAnswer answer(TelegramAsk ask) {
                return BotAnswer.withoutAi("du lieu");
            }

            @Override
            public String pressed(Press press) {
                throw new IllegalStateException("loi thu");
            }
        });
        telegram.press(10, OWNER, "ask:7", 56, 55, "mai có gì");

        assertThat(reader.poll()).isZero();

        assertThat(telegram.calls("answerCallbackQuery")).singleElement()
                .satisfies(params -> assertThat(params).containsEntry("text", ButlerMessages.FAILED));
        assertThat(output).contains("Khong lam duoc viec cua nut Telegram ask:7").doesNotContain("mai có gì");
    }

    @Test
    void theGroupGetsTheMenuTooAndBothBotsAreChecked(CapturedOutput output) {
        TelegramCommandReader reader = inGroup(new RecordingDesk());
        reader.poll();
        reader.poll();

        assertThat(telegram.calls("setMyCommands")).extracting(params -> params.get("scope"))
                .containsExactly(TelegramJson.chatScope(OWNER), TelegramJson.chatScope(GROUP));
        assertThat(telegram.calls("getMe")).hasSize(1);
        assertThat(telegram.calls(true, "getChat")).containsExactly(Map.of("chat_id", GROUP));
        assertThat(output).contains("bot Claude da o trong nhom");
    }

    @Test
    void theTokenNeverReachesTheLog(CapturedOutput output) {
        telegram.fail(404, "{\"ok\":false,\"description\":\"no bot " + FakeTelegram.TOKEN + "\"}");
        TelegramCommandReader reader = reader();
        reader.poll();
        telegram.close();
        reader.poll();

        assertThat(output).contains("Telegram 404: no bot ***").contains("Lỗi kết nối tới Telegram")
                .doesNotContain(FakeTelegram.TOKEN).doesNotContain("AAHsecret");
    }
}
