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
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Duong goi Telegram Bot API, dung chung cho gui tin (SRS R12) va nhan lenh (SRS TG4). Dung HttpClient cua JDK, gui
 * dang form. Khong nem loi: loi mang, het gio va loi Telegram deu nam trong {@link Reply}.
 *
 * <p>CHONG LO TOKEN, chi mot cho nay giu token: bot token nam trong {@link #methodBase}. Lop nay khong ghi log; ly do
 * loi chi gom ma HTTP, mo ta cua Telegram va TEN loai loi, KHONG BAO GIO dung getMessage() cua loi ket noi (thuong kem
 * ca URL co token). Them mot lop chan cuoi: neu ly do loi chua token thi thay bang "***".
 */
public final class TelegramApi {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    /** Dinh dang token cua BotFather: so, dau hai cham, chu so va - _. */
    private static final Pattern TOKEN_FORMAT = Pattern.compile("\\d+:[A-Za-z0-9_-]+");

    /** Ket qua mot lan goi. body la noi dung Telegram tra ve, chi co khi ok. */
    public record Reply(SendResult result, String body) {

        public boolean ok() {
            return result.isDelivered();
        }
    }

    private final HttpClient http;
    private final String methodBase;
    private final String botToken;

    public TelegramApi(String baseUrl, String botToken) {
        this(baseUrl, botToken, CONNECT_TIMEOUT);
    }

    /** Dung dang token cua BotFather hay khong. */
    public static boolean isToken(String value) {
        return value != null && TOKEN_FORMAT.matcher(value).matches();
    }

    TelegramApi(String baseUrl, String botToken, Duration connectTimeout) {
        // Kiem dinh dang truoc khi dung URI: URI.create bao loi kem ca chuoi (co token) neu token co ky tu la.
        if (!isToken(botToken)) {
            throw new IllegalStateException(
                    "APP_TELEGRAM_BOT_TOKEN sai dinh dang (mong doi <so>:<chu so>, lay tu BotFather)");
        }
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.methodBase = base + "/bot" + botToken + "/";
        this.botToken = botToken;
        this.http = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
    }

    /** Goi mot phuong thuc cua Bot API, vi du sendMessage. timeout la thoi gian cho phan hoi. */
    public Reply call(String method, Map<String, String> params, Duration timeout) {
        String form = params.entrySet().stream()
                .map(param -> encode(param.getKey()) + "=" + encode(param.getValue()))
                .collect(Collectors.joining("&"));
        HttpRequest request = HttpRequest.newBuilder(URI.create(methodBase + method))
                .timeout(timeout)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<String> response =
                    http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            SendResult result = withoutToken(TelegramReply.classify(response.statusCode(), response.body()));
            return new Reply(result, result.isDelivered() ? response.body() : null);
        } catch (HttpTimeoutException timedOut) {
            return failed("Hết thời gian chờ Telegram");
        } catch (IOException error) {
            return failed("Lỗi kết nối tới Telegram (" + error.getClass().getSimpleName() + ")");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return failed("Bị ngắt khi gọi Telegram");
        }
    }

    private static Reply failed(String detail) {
        return new Reply(SendResult.transientError(detail, null), null);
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
