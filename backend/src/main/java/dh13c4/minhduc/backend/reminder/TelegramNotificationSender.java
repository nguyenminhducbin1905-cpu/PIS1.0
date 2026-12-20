package dh13c4.minhduc.backend.reminder;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Gui nhac qua Telegram Bot API, phuong thuc sendMessage (SRS R12). Dung HttpClient cua JDK, gui dang form, tin la
 * chu thuong (khong parse_mode nen khong lo ky tu dac biet). chat_id doc tu app_user.telegram_chat_id moi lan gui.
 *
 * <p>CHONG LO TOKEN: bot token chi nam trong {@link #endpoint}. Lop nay khong ghi log; ly do loi (detail) chi gom ma
 * HTTP, mo ta cua Telegram va TEN loai loi, KHONG BAO GIO dung getMessage() cua loi ket noi (thuong kem ca URL co
 * token). Them mot lop chan cuoi: neu detail chua token thi thay bang "***".
 */
public class TelegramNotificationSender implements NotificationSender {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    /**
     * Thoi gian toi da cua mot lan gui (cho ket noi cong cho phan hoi). Xoa toan bo dung so nay de biet bao lau sau thi
     * mot tin dang gui chac chan da xong (SRS D10), nen doi hai thoi gian cho tren thi lan kiem lai tu doi theo.
     */
    public static Duration maxAttemptDuration() {
        return CONNECT_TIMEOUT.plus(REQUEST_TIMEOUT);
    }

    /** Dinh dang token cua BotFather: so, dau hai cham, chu so va - _. */
    private static final Pattern TOKEN_FORMAT = Pattern.compile("\\d+:[A-Za-z0-9_-]+");

    private final HttpClient http;
    private final URI endpoint;
    private final String botToken;
    private final Supplier<String> chatId;
    private final Duration requestTimeout;

    public TelegramNotificationSender(String apiBaseUrl, String botToken, Supplier<String> chatId) {
        this(apiBaseUrl, botToken, chatId, CONNECT_TIMEOUT, REQUEST_TIMEOUT);
    }

    TelegramNotificationSender(
            String apiBaseUrl, String botToken, Supplier<String> chatId, Duration connectTimeout,
            Duration requestTimeout) {
        // Kiem dinh dang truoc khi dung URI: URI.create bao loi kem ca chuoi (co token) neu token co ky tu la.
        if (botToken == null || !TOKEN_FORMAT.matcher(botToken).matches()) {
            throw new IllegalStateException(
                    "APP_TELEGRAM_BOT_TOKEN sai dinh dang (mong doi <so>:<chu so>, lay tu BotFather)");
        }
        String base = apiBaseUrl.endsWith("/") ? apiBaseUrl.substring(0, apiBaseUrl.length() - 1) : apiBaseUrl;
        this.endpoint = URI.create(base + "/bot" + botToken + "/sendMessage");
        this.botToken = botToken;
        this.chatId = chatId;
        this.requestTimeout = requestTimeout;
        this.http = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
    }

    @Override
    public SendResult send(String text) {
        String chat = chatId.get();
        if (chat == null || chat.isBlank()) {
            return SendResult.permanentError("Chưa có chat_id Telegram (APP_TELEGRAM_CHAT_ID)");
        }
        String form = "chat_id=" + encode(chat.trim()) + "&text=" + encode(text);
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(requestTimeout)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return withoutToken(TelegramReply.classify(response.statusCode(), response.body()));
        } catch (HttpTimeoutException timeout) {
            return SendResult.transientError("Hết thời gian chờ Telegram", null);
        } catch (IOException error) {
            return SendResult.transientError("Lỗi kết nối tới Telegram (" + error.getClass().getSimpleName() + ")", null);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return SendResult.transientError("Bị ngắt khi gửi Telegram", null);
        }
    }

    private SendResult withoutToken(SendResult result) {
        if (result.detail() == null || !result.detail().contains(botToken)) {
            return result;
        }
        return new SendResult(result.result(), result.detail().replace(botToken, "***"), result.retryAfter());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
