package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.ReminderRules.AttemptResult;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Gui Telegram qua mot may chu HTTP gia cua JDK tren localhost (SRS R12): dung duong dan va noi dung, phan loai loi,
 * va token KHONG BAO GIO nam trong ly do loi (ly do loi di vao notification_log va banner). Khong can mang that.
 */
class TelegramNotificationSenderTest {

    private static final String TOKEN = "123456789:AAHsecretTOKEN_value-xyz";

    private HttpServer server;
    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger requestCount = new AtomicInteger();
    private volatile int replyStatus = 200;
    private volatile String replyBody = "{\"ok\":true,\"result\":{}}";
    private volatile long replyDelayMillis;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            requestPath.set(exchange.getRequestURI().getPath());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            try {
                Thread.sleep(replyDelayMillis);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            byte[] bytes = replyBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(replyStatus, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private TelegramNotificationSender sender(String chatId) {
        return sender(chatId, "server");
    }

    private TelegramNotificationSender sender(String chatId, String instance) {
        return new TelegramNotificationSender(
                new TelegramApi(baseUrl() + "/", TOKEN),
                () -> chatId,
                new InstanceName(instance),
                Duration.ofMillis(500));
    }

    private String sentText() {
        return Stream.of(requestBody.get().split("&"))
                .filter(pair -> pair.startsWith("text="))
                .map(pair -> URLDecoder.decode(pair.substring("text=".length()), StandardCharsets.UTF_8))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void aMessageIsPostedToSendMessageAsPlainText() {
        SendResult result = sender("987654").send("Nhắc việc: Đọc TOEIC & nghe\nHạn: 23:59 21/12/2026");

        assertThat(result.result()).isEqualTo(AttemptResult.DELIVERED);
        assertThat(requestPath.get()).isEqualTo("/bot" + TOKEN + "/sendMessage");
        List<String> fields = new ArrayList<>();
        for (String pair : requestBody.get().split("&")) {
            fields.add(URLDecoder.decode(pair, StandardCharsets.UTF_8));
        }
        assertThat(fields).containsExactlyInAnyOrder(
                "chat_id=987654", "text=Nhắc việc: Đọc TOEIC & nghe\nHạn: 23:59 21/12/2026");
        assertThat(requestBody.get()).doesNotContain("parse_mode");
    }

    @Test
    void aCopyThatIsNotTheServerStartsEveryMessageWithItsName() {
        sender("987654", "").send("Quá hạn: 0 việc");
        assertThat(sentText()).isEqualTo("[dev] Quá hạn: 0 việc");

        requestCount.set(0);
        sender("987654", "pis-dev-2").send(("x".repeat(2047) + "\n").repeat(3));
        assertThat(requestCount.get()).isEqualTo(3); // khong co nhan thi hai dong vua mot tin
        assertThat(sentText()).startsWith("[pis-dev-2] x").hasSizeLessThanOrEqualTo(4096);
    }

    @Test
    void aLongTextIsCutBetweenLinesWithoutLosingAny() {
        String text = IntStream.range(0, 100).mapToObj(i -> "• việc " + i + " " + "x".repeat(150))
                .collect(Collectors.joining("\n"));

        List<String> parts = TelegramNotificationSender.parts(text, 4096);

        assertThat(parts).hasSize(4).allSatisfy(part -> assertThat(part).hasSizeBetween(1, 4096).startsWith("• việc "));
        assertThat(String.join("\n", parts)).isEqualTo(text);
        assertThat(TelegramNotificationSender.parts("một dòng", 4096)).containsExactly("một dòng");
        assertThat(TelegramNotificationSender.parts("x".repeat(4096), 4096)).hasSize(1);
    }

    @Test
    void aLongTextStopsAtTheFirstPartThatFails() {
        replyStatus = 403;

        SendResult result = sender("987654").send(("x".repeat(3000) + "\n").repeat(3));

        assertThat(result.result()).isEqualTo(AttemptResult.PERMANENT_ERROR);
        assertThat(requestCount.get()).isEqualTo(1);
    }

    @Test
    void aBlockedBotIsAPermanentErrorWithoutTheToken() {
        replyStatus = 403;
        replyBody = "{\"ok\":false,\"error_code\":403,\"description\":\"Forbidden: bot was blocked by the user\"}";

        SendResult result = sender("987654").send("x");

        assertThat(result.result()).isEqualTo(AttemptResult.PERMANENT_ERROR);
        assertThat(result.detail()).isEqualTo("Telegram 403: Forbidden: bot was blocked by the user");
    }

    @Test
    void tooManyRequestsIsTransientWithRetryAfter() {
        replyStatus = 429;
        replyBody = "{\"ok\":false,\"error_code\":429,\"parameters\":{\"retry_after\":30}}";

        SendResult result = sender("987654").send("x");

        assertThat(result.result()).isEqualTo(AttemptResult.TRANSIENT_ERROR);
        assertThat(result.retryAfter()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void aSlowServerIsATransientTimeout() {
        replyDelayMillis = 1_500;

        SendResult result = sender("987654").send("x");

        assertThat(result.result()).isEqualTo(AttemptResult.TRANSIENT_ERROR);
        assertThat(result.detail()).isEqualTo("Hết thời gian chờ Telegram").doesNotContain(TOKEN);
    }

    @Test
    void aRefusedConnectionIsTransientAndNeverShowsTheToken() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        TelegramNotificationSender refused = new TelegramNotificationSender(
                new TelegramApi("http://127.0.0.1:" + closedPort, TOKEN),
                () -> "987654",
                new InstanceName("server"),
                Duration.ofSeconds(2));

        SendResult result = refused.send("x");

        assertThat(result.result()).isEqualTo(AttemptResult.TRANSIENT_ERROR);
        assertThat(result.detail()).startsWith("Lỗi kết nối tới Telegram (").doesNotContain(TOKEN).doesNotContain("bot");
    }

    @Test
    void aDescriptionThatEchoesTheTokenIsMasked() {
        replyStatus = 400;
        replyBody = "{\"ok\":false,\"description\":\"bad token " + TOKEN + "\"}";

        SendResult result = sender("987654").send("x");

        assertThat(result.detail()).isEqualTo("Telegram 400: bad token ***");
    }

    @Test
    void aMissingChatIdFailsWithoutCallingTelegram() {
        SendResult result = sender(null).send("x");

        assertThat(result.result()).isEqualTo(AttemptResult.PERMANENT_ERROR);
        assertThat(result.detail()).contains("chat_id");
        assertThat(requestPath.get()).isNull();
    }

    @Test
    void aMalformedTokenIsRejectedWithoutEchoingIt() {
        String malformed = "not a token ^^ secret";

        assertThatThrownBy(() -> new TelegramApi(baseUrl(), malformed))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("secret");
    }
}
