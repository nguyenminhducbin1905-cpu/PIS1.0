package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import dh13c4.minhduc.backend.user.OwnerAccount;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Bat va tat luong doc lenh Telegram (SRS TG4) theo vong doi cua app. Chi doc khi tin nhac dang gui qua Telegram
 * (app.notify.sender=telegram), va doc dung bot do. Tat rieng phan nay bang app.telegram.commands.enabled=false.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.telegram.commands.enabled", havingValue = "true")
class TelegramCommandListener {

    private static final Duration STOP_TIMEOUT = Duration.ofSeconds(5);

    private final NotificationSender sender;
    private final OwnerAccount owner;
    private final TelegramAnswers answers;
    private final QuestionAnswers questions;
    private Thread reader;

    TelegramCommandListener(
            NotificationSender sender, OwnerAccount owner, TelegramAnswers answers, QuestionAnswers questions) {
        this.sender = sender;
        this.owner = owner;
        this.answers = answers;
        this.questions = questions;
    }

    /** Doi app san sang: luc do AdminSeeder da dong bo chat_id cua chu tu .env. */
    @EventListener(ApplicationReadyEvent.class)
    void start() {
        if (!(sender instanceof TelegramNotificationSender telegram)) {
            log.info("Nhan lenh Telegram: tat (tin nhac khong gui qua Telegram)");
            return;
        }
        reader = Thread.ofPlatform()
                .name("telegram-commands")
                .daemon()
                .start(new TelegramCommandReader(
                        telegram.api(), sender, owner::telegramChatId, ask -> answers.answer(ask, questions)));
        log.info("Nhan lenh Telegram: bat");
    }

    @PreDestroy
    void stop() throws InterruptedException {
        if (reader != null) {
            reader.interrupt();
            reader.join(STOP_TIMEOUT);
        }
    }
}
