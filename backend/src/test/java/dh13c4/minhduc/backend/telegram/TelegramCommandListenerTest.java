package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Luong doc lenh (SRS TG4): chi co khi gui tin qua Telegram, va dung ngay khi app tat du dang cho Telegram. */
class TelegramCommandListenerTest {

    private final OwnerAccount owner = mock(OwnerAccount.class);
    private final TelegramAnswers answers = mock(TelegramAnswers.class);
    private final QuestionAnswers questions = question -> "khong hoi toi";

    @Test
    void logModeReadsNothing() throws InterruptedException {
        TelegramCommandListener listener =
                new TelegramCommandListener(text -> SendResult.delivered(), owner, answers, questions);

        listener.start();

        assertThat(readerThreads()).isEmpty();
        listener.stop();
    }

    @Test
    void telegramModeAnswersAndStopsWhileWaitingForMessages() throws Exception {
        when(owner.telegramChatId()).thenReturn(OWNER);
        when(answers.answer(new TelegramAsk(TelegramCommand.TODAY, null, null), questions))
                .thenReturn("du lieu hom nay");
        try (FakeTelegram telegram = new FakeTelegram(Duration.ofSeconds(20))) {
            TelegramApi api = new TelegramApi(telegram.baseUrl(), FakeTelegram.TOKEN);
            TelegramCommandListener listener = new TelegramCommandListener(
                    new TelegramNotificationSender(api, () -> OWNER, new InstanceName("server")), owner, answers,
                    questions);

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

    private static List<Thread> readerThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(thread -> thread.getName().equals("telegram-commands"))
                .toList();
    }
}
