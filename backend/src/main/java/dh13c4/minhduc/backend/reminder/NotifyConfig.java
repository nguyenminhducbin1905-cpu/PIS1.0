package dh13c4.minhduc.backend.reminder;

import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.user.OwnerAccount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Chon kenh gui nhac theo app.notify.sender (bien APP_NOTIFY_SENDER), SRS R12. Thuoc tinh KHONG co mac dinh: thieu
 * thi Spring bao loi placeholder luc khoi dong; gia tri la thi bao loi o day. Che do telegram bat buoc co bot token va
 * chat_id, thieu thi khong khoi dong. Dong log khoi dong ghi che do dang dung, KHONG BAO GIO ghi token.
 */
@Slf4j
@Configuration
public class NotifyConfig {

    @Bean
    NotificationSender notificationSender(
            @Value("${app.notify.sender}") String mode,
            @Value("${app.telegram.bot-token}") String botToken,
            @Value("${app.telegram.chat-id}") String chatId,
            @Value("${app.telegram.api-base-url}") String apiBaseUrl,
            OwnerAccount owner,
            InstanceName instance) {
        String chosen = mode.trim();
        NotificationSender sender = switch (chosen) {
            case "log" -> new LogNotificationSender();
            case "telegram" -> telegram(botToken, chatId, apiBaseUrl, owner, instance);
            default -> throw new IllegalStateException(
                    "app.notify.sender (bien APP_NOTIFY_SENDER) phai la 'log' hoac 'telegram'. Nhan: '" + mode + "'");
        };
        log.info("Che do gui nhac: {}", chosen);
        return sender;
    }

    private static NotificationSender telegram(
            String botToken, String chatId, String apiBaseUrl, OwnerAccount owner, InstanceName instance) {
        if (botToken.isBlank()) {
            throw new IllegalStateException("Che do telegram can APP_TELEGRAM_BOT_TOKEN trong .env (hoac app.env)");
        }
        if (chatId.isBlank()) {
            throw new IllegalStateException("Che do telegram can APP_TELEGRAM_CHAT_ID trong .env (hoac app.env)");
        }
        // chat_id doc tu app_user moi lan gui (AdminSeeder dong bo tu .env luc khoi dong), dung mot nguon (R12).
        return new TelegramNotificationSender(
                new TelegramApi(apiBaseUrl.trim(), botToken.trim()), () -> owner.telegramChatId(), instance);
    }
}
