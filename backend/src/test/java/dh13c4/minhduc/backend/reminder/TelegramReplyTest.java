package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.reminder.ReminderRules.AttemptResult;
import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Phan loai phan hoi Telegram (SRS R12, muc Loi gui): loi co dinh thi FAILED ngay, loi tam thoi moi thu lai. */
class TelegramReplyTest {

    static Stream<Arguments> replies() {
        return Stream.of(
                Arguments.of(200, "{\"ok\":true,\"result\":{\"message_id\":1}}", AttemptResult.DELIVERED, null),
                Arguments.of(200, "{\"ok\":false,\"description\":\"la\"}", AttemptResult.PERMANENT_ERROR,
                        "Telegram từ chối: la"),
                Arguments.of(400, "{\"ok\":false,\"error_code\":400,\"description\":\"Bad Request: chat not found\"}",
                        AttemptResult.PERMANENT_ERROR, "Telegram 400: Bad Request: chat not found"),
                Arguments.of(401, "{\"ok\":false,\"error_code\":401,\"description\":\"Unauthorized\"}",
                        AttemptResult.PERMANENT_ERROR, "Telegram 401: Unauthorized"),
                Arguments.of(403, "{\"ok\":false,\"error_code\":403,\"description\":\"Forbidden: bot was blocked by the user\"}",
                        AttemptResult.PERMANENT_ERROR, "Telegram 403: Forbidden: bot was blocked by the user"),
                Arguments.of(404, "{\"ok\":false,\"error_code\":404,\"description\":\"Not Found\"}",
                        AttemptResult.PERMANENT_ERROR, "Telegram 404: Not Found"),
                Arguments.of(502, "<html>Bad Gateway</html>", AttemptResult.TRANSIENT_ERROR, "Telegram 502"),
                Arguments.of(500, "{\"ok\":false,\"description\":\"Internal Server Error\"}",
                        AttemptResult.TRANSIENT_ERROR, "Telegram 500: Internal Server Error"));
    }

    @ParameterizedTest(name = "{0} -> {2}")
    @MethodSource("replies")
    void classify(int status, String body, AttemptResult expected, String detail) {
        SendResult result = TelegramReply.classify(status, body);

        assertThat(result.result()).isEqualTo(expected);
        assertThat(result.detail()).isEqualTo(detail);
    }

    @Test
    void tooManyRequestsWaitsForRetryAfter() {
        SendResult result = TelegramReply.classify(429,
                "{\"ok\":false,\"error_code\":429,\"description\":\"Too Many Requests: retry after 7\","
                        + "\"parameters\":{\"retry_after\":7}}");

        assertThat(result.result()).isEqualTo(AttemptResult.TRANSIENT_ERROR);
        assertThat(result.retryAfter()).isEqualTo(Duration.ofSeconds(7));
    }

    @Test
    void escapedQuotesInTheDescriptionAreReadable() {
        SendResult result = TelegramReply.classify(400, "{\"description\":\"Bad Request: can't parse \\\"x\\\"\"}");

        assertThat(result.detail()).isEqualTo("Telegram 400: Bad Request: can't parse \"x\"");
    }
}
