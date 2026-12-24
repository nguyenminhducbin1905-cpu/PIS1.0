package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * Chon kenh gui (SRS R12): gia tri la, hoac che do telegram thieu token hay chat_id, thi app KHONG khoi dong (loi o
 * day), va thong bao loi khong chua token. Thieu han app.notify.sender thi Spring bao loi placeholder truoc khi toi day.
 */
class NotifyConfigTest {

    private static final String API = "https://api.telegram.org";
    private final NotifyConfig config = new NotifyConfig();

    @Test
    void logModeLogsInsteadOfSending() {
        assertThat(config.notificationSender(" log ", "", "", API, null, null))
                .isInstanceOf(LogNotificationSender.class);
    }

    @Test
    void anUnknownModeStopsTheApp() {
        assertThatThrownBy(() -> config.notificationSender("sms", "", "", API, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("'log' hoac 'telegram'");
    }

    @Test
    void telegramModeNeedsATokenAndAChatId() {
        assertThatThrownBy(() -> config.notificationSender("telegram", "", "987654", API, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_TELEGRAM_BOT_TOKEN");
        assertThatThrownBy(() -> config.notificationSender("telegram", "123:abc", " ", API, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_TELEGRAM_CHAT_ID");
    }

    @Test
    void aMalformedTokenStopsTheAppWithoutEchoingIt() {
        assertThatThrownBy(() -> config.notificationSender("telegram", "bad token secret", "987654", API, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("secret");
    }
}
