package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.GROUP;
import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Luong doc lenh (SRS TG4): chi co khi gui tin qua Telegram, va dung ngay khi app tat du dang cho Telegram. */
class TelegramCommandListenerTest {

    private static final InstanceName SERVER = new InstanceName("server");

    private final OwnerAccount owner = mock(OwnerAccount.class);
    private final TelegramAnswers answers = mock(TelegramAnswers.class);
    private final QuestionAnswers questions = question -> BotAnswer.withoutAi("khong hoi toi");
    private final ClaudeButtons claude = mock(ClaudeButtons.class);

    private TelegramCommandListener listener(NotificationSender sender, String baseUrl) {
        TelegramGroup group = new TelegramGroup(
                sender, SERVER, GROUP, FakeTelegram.CLAUDE_TOKEN, FakeTelegram.TOKEN, OWNER, baseUrl);
        return new TelegramCommandListener(sender, owner, group, answers, questions, claude);
    }

    @Test
    void logModeReadsNothing() throws InterruptedException {
        TelegramCommandListener listener = listener(text -> SendResult.delivered(), "http://khong-dung-toi");

        listener.start();

        assertThat(readerThreads()).isEmpty();
        listener.stop();
    }

    @Test
    void telegramModeAnswersAndStopsWhileWaitingForMessages() throws Exception {
        when(owner.telegramChatId()).thenReturn(OWNER);
        when(answers.answer(new TelegramAsk(TelegramCommand.TODAY, null, null, null), questions))
                .thenReturn(BotAnswer.withoutAi("du lieu hom nay"));
        try (FakeTelegram telegram = new FakeTelegram(Duration.ofSeconds(20))) {
            TelegramApi api = new TelegramApi(telegram.baseUrl(), FakeTelegram.TOKEN);
            TelegramCommandListener listener =
                    listener(new TelegramNotificationSender(api, () -> OWNER, SERVER), telegram.baseUrl());

            listener.start();
            telegram.receive(1, OWNER, "/homnay");
            await().atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu hom nay"));
            await().atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> assertThat(telegram.calls("getUpdates")).hasSize(2));

            long started = System.nanoTime();
            listener.stop();

            assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(4));
            assertThat(readerThreads()).isEmpty();
        }
    }

    /** Nut nao dat duoi cau tra loi va bam thi lam gi deu do phan Hoi Claude quyet dinh, voi tu cach chu. */
    @Test
    void theClaudePartDecidesTheButtonsAndHandlesThePresses() throws Exception {
        BotAnswer answer = new BotAnswer("cau tra loi", true, 7L);
        when(owner.telegramChatId()).thenReturn(OWNER);
        when(answers.answer(any(), eq(questions))).thenReturn(answer);
        when(claude.under("mai co gi", answer)).thenReturn(List.of(List.of(new Button("Hỏi Claude", "ask:7"))));
        when(answers.pressed(new Press("bam-2", "ask:7", 31, 30L, "mai co gi"), claude)).thenReturn("Hết lượt");
        try (FakeTelegram telegram = new FakeTelegram(Duration.ofMillis(200))) {
            TelegramApi api = new TelegramApi(telegram.baseUrl(), FakeTelegram.TOKEN);
            TelegramCommandListener listener =
                    listener(new TelegramNotificationSender(api, () -> OWNER, SERVER), telegram.baseUrl());
            listener.start();
            telegram.receiveInGroup(1, OWNER, 30, "mai co gi");
            telegram.press(2, OWNER, "ask:7", 31, 30, "mai co gi");

            await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                    assertThat(telegram.calls("answerCallbackQuery")).singleElement()
                            .satisfies(params -> assertThat(params).containsEntry("text", "Hết lượt")));
            listener.stop();

            assertThat(telegram.calls("sendMessage")).singleElement().satisfies(params ->
                    assertThat(params.get("reply_markup")).contains("Hỏi Claude"));
        }
    }

    private static List<Thread> readerThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> thread.getName().equals("telegram-commands"))
                .toList();
    }
}
