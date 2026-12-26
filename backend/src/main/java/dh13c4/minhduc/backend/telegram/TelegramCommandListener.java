package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import dh13c4.minhduc.backend.user.OwnerAccount;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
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
    private final TelegramGroup group;
    private final TelegramAnswers answers;
    private final QuestionAnswers questions;
    private final ClaudeButtons claude;
    private Thread reader;

    TelegramCommandListener(
            NotificationSender sender,
            OwnerAccount owner,
            TelegramGroup group,
            TelegramAnswers answers,
            QuestionAnswers questions,
            ClaudeButtons claude) {
        this.sender = sender;
        this.owner = owner;
        this.group = group;
        this.answers = answers;
        this.questions = questions;
        this.claude = claude;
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
                        telegram.api(), telegram, group, owner::telegramChatId, new OwnerDesk()));
        log.info("Nhan lenh Telegram: bat{}", group.exists() ? ", ca trong nhom" : "");
    }

    private class OwnerDesk implements TelegramCommandReader.Desk {

        @Override
        public BotAnswer answer(TelegramAsk ask) {
            return answers.answer(ask, questions);
        }

        @Override
        public List<List<Button>> under(String question, BotAnswer answer) {
            return claude.under(question, answer);
        }

        @Override
        public String pressed(Press press) {
            return answers.pressed(press, claude);
        }

        @Override
        public Optional<BotAnswer> changed(Press press) {
            return answers.changed(press, questions);
        }

        @Override
        public String called(String question, long messageId) {
            return answers.called(question, messageId, claude);
        }
    }

    @PreDestroy
    void stop() throws InterruptedException {
        if (reader != null) {
            reader.interrupt();
            reader.join(STOP_TIMEOUT);
        }
    }
}
