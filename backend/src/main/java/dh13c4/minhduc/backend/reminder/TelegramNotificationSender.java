package dh13c4.minhduc.backend.reminder;

import java.time.Duration;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Gui tin cho chu qua Telegram, phuong thuc sendMessage (SRS R12). Tin la chu thuong (khong parse_mode nen khong lo ky
 * tu dac biet). chat_id doc tu app_user.telegram_chat_id moi lan gui, nen tin chi co the toi dung chu. Ket noi va chong
 * lo token nam o {@link TelegramApi}.
 */
public class TelegramNotificationSender implements NotificationSender {

    static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    /**
     * Thoi gian toi da cua mot lan gui (cho ket noi cong cho phan hoi). Xoa toan bo dung so nay de biet bao lau sau thi
     * mot tin dang gui chac chan da xong (SRS D10), nen doi hai thoi gian cho nay thi lan kiem lai tu doi theo.
     */
    public static Duration maxAttemptDuration() {
        return TelegramApi.CONNECT_TIMEOUT.plus(REQUEST_TIMEOUT);
    }

    private final TelegramApi api;
    private final Supplier<String> chatId;
    private final Duration requestTimeout;

    public TelegramNotificationSender(TelegramApi api, Supplier<String> chatId) {
        this(api, chatId, REQUEST_TIMEOUT);
    }

    TelegramNotificationSender(TelegramApi api, Supplier<String> chatId, Duration requestTimeout) {
        this.api = api;
        this.chatId = chatId;
        this.requestTimeout = requestTimeout;
    }

    @Override
    public SendResult send(String text) {
        String chat = chatId.get();
        if (chat == null || chat.isBlank()) {
            return SendResult.permanentError("Chưa có chat_id Telegram (APP_TELEGRAM_CHAT_ID)");
        }
        return api.call("sendMessage", Map.of("chat_id", chat.trim(), "text", text), requestTimeout).result();
    }

    /** Duong goi cua chinh bot nay, de phan nhan lenh doc dung bot dang gui tin (SRS TG4). */
    public TelegramApi api() {
        return api;
    }
}
