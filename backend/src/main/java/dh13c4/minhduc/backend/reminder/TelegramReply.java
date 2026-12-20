package dh13c4.minhduc.backend.reminder;

import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phan loai phan hoi cua Telegram Bot API (SRS R12, muc Loi gui), lop thuan. Chi doc ba truong can thiet (ok,
 * description, parameters.retry_after) bang bieu thuc chinh quy, khong can thu vien JSON.
 * <ul>
 *   <li>2xx va ok=true: gui duoc.</li>
 *   <li>429: loi tam thoi, cho it nhat retry_after.</li>
 *   <li>5xx: loi tam thoi.</li>
 *   <li>Con lai (400 sai chat_id, 401 sai token, 403 bot bi chan, 404 duong dan sai, 2xx ma ok=false): loi co dinh.</li>
 * </ul>
 */
final class TelegramReply {

    private static final Pattern OK_TRUE = Pattern.compile("\"ok\"\\s*:\\s*true");
    private static final Pattern DESCRIPTION = Pattern.compile("\"description\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");
    private static final Pattern RETRY_AFTER = Pattern.compile("\"retry_after\"\\s*:\\s*(\\d+)");
    private static final int MAX_DESCRIPTION = 200;

    private TelegramReply() {
    }

    static SendResult classify(int status, String body) {
        String text = body == null ? "" : body;
        String description = description(text);
        if (status >= 200 && status < 300) {
            if (OK_TRUE.matcher(text).find()) {
                return SendResult.delivered();
            }
            return SendResult.permanentError(
                    "Telegram từ chối" + (description != null ? ": " + description : " (phản hồi không có ok=true)"));
        }
        String detail = "Telegram " + status + (description != null ? ": " + description : "");
        if (status == 429) {
            return SendResult.transientError(detail, retryAfter(text));
        }
        if (status >= 500) {
            return SendResult.transientError(detail, null);
        }
        return SendResult.permanentError(detail);
    }

    private static String description(String body) {
        Matcher matcher = DESCRIPTION.matcher(body);
        if (!matcher.find()) {
            return null;
        }
        String value = matcher.group(1)
                .replace("\\\"", "\"")
                .replace("\\/", "/")
                .replace("\\n", " ")
                .replace("\\\\", "\\");
        return value.length() > MAX_DESCRIPTION ? value.substring(0, MAX_DESCRIPTION) : value;
    }

    private static Duration retryAfter(String body) {
        Matcher matcher = RETRY_AFTER.matcher(body);
        return matcher.find() ? Duration.ofSeconds(Long.parseLong(matcher.group(1))) : null;
    }
}
