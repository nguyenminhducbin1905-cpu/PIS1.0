package dh13c4.minhduc.backend.telegram;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Telegram gia tren localhost cho cac test nhan tin (SRS TG2 den TG8): getUpdates tra lan luot cac phan hoi da xep
 * san, het thi giu cau hoi toi da longPoll roi tra danh sach rong; moi loi goi cua ca hai bot deu duoc ghi lai. Khong
 * can mang that.
 */
public final class FakeTelegram implements AutoCloseable {

    public static final String TOKEN = "123456789:AAHsecretTOKEN_value-xyz";
    public static final String OWNER = "987654";
    /** Bot Claude, chi dang tin vao nhom (TG8). */
    public static final String CLAUDE_TOKEN = "555666777:BBclaudeTOKEN_value-abc";
    public static final String GROUP = "-1001234567890";

    /** Mot loi goi cua mot trong hai bot. */
    public record Call(boolean byClaude, String method, Map<String, String> params) {
    }

    private record Answer(int status, String body) {
    }

    private static final Answer NOTHING_NEW = new Answer(200, "{\"ok\":true,\"result\":[]}");

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final LinkedBlockingQueue<Answer> updates = new LinkedBlockingQueue<>();
    private final List<Call> calls = new CopyOnWriteArrayList<>();
    /** Cau tra loi dat rieng cho mot phuong thuc cua mot bot, vi du "truesendRichMessage" la cua bot Claude. */
    private final Map<String, Answer> refusals = new ConcurrentHashMap<>();
    private final Duration longPoll;

    public FakeTelegram(Duration longPoll) throws IOException {
        this.longPoll = longPoll;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(executor);
        server.createContext("/bot" + TOKEN + "/", exchange -> handle(exchange, false));
        server.createContext("/bot" + CLAUDE_TOKEN + "/", exchange -> handle(exchange, true));
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Xep san mot loat tin; moi tin la chatId va chu. updateId tang dan tu firstUpdateId. */
    public void receive(long firstUpdateId, String... chatIdsAndTexts) {
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < chatIdsAndTexts.length; i += 2) {
            long id = firstUpdateId + i / 2;
            items.append(i == 0 ? "" : ",").append("""
                    {"update_id":%d,"message":{"message_id":%d,"from":{"id":%3$s},"chat":{"id":%3$s,"type":"private"},
                     "text":"%4$s"}}""".formatted(id, id, chatIdsAndTexts[i], chatIdsAndTexts[i + 1]));
        }
        updates.add(new Answer(200, "{\"ok\":true,\"result\":[" + items + "]}"));
    }

    /** Mot nguoi nhan trong nhom. text null la tin cua chinh Telegram, vi du "da them bot vao nhom". */
    public void receiveInGroup(long updateId, String from, long messageId, String text) {
        updates.add(new Answer(200, """
                {"ok":true,"result":[{"update_id":%d,"message":{"message_id":%d,"from":{"id":%s},
                 "chat":{"id":%s,"type":"supergroup"}%s}}]}""".formatted(updateId, messageId, from, GROUP,
                text == null ? "" : ",\"text\":\"" + text + "\"")));
    }

    /** Mot nguoi bam nut o tin messageId, tin do tra loi cau hoi questionId. question null la cau hoi da bi xoa. */
    public void press(long updateId, String from, String data, long messageId, long questionId, String question) {
        String repliedTo = question == null ? "" : """
                ,"reply_to_message":{"message_id":%d,"text":"%s"}""".formatted(questionId, question);
        updates.add(new Answer(200, """
                {"ok":true,"result":[{"update_id":%d,"callback_query":{"id":"bam-%d","from":{"id":%s},"data":"%s",
                 "message":{"message_id":%d,"from":{"id":1},"chat":{"id":%s,"type":"supergroup"}%s}}}]}"""
                .formatted(updateId, updateId, from, data, messageId, GROUP, repliedTo)));
    }

    /** Chu bam nut trong khung chat rieng. */
    public void pressPrivately(long updateId, String from, String data, long messageId) {
        updates.add(new Answer(200, """
                {"ok":true,"result":[{"update_id":%1$d,"callback_query":{"id":"bam-%1$d","from":{"id":%2$s},
                 "data":"%3$s","message":{"message_id":%4$d,"from":{"id":1},"chat":{"id":%2$s,"type":"private"}}}}]}"""
                .formatted(updateId, from, data, messageId)));
    }

    /** Xep san mot phan hoi loi cho getUpdates. */
    void fail(int status, String body) {
        updates.add(new Answer(status, body));
    }

    /** Tu gio Telegram tra loi nhu the nay cho mot phuong thuc cua mot bot. status 200 la nhan lai nhu thuong. */
    public void answerWith(boolean claude, String method, int status, String body) {
        refusals.put(claude + method, new Answer(status, body));
    }

    /** Cac loi goi cua bot PIS. */
    public List<Map<String, String>> calls(String method) {
        return calls(false, method);
    }

    public List<Map<String, String>> calls(boolean byClaude, String method) {
        return calls.stream().filter(call -> call.byClaude() == byClaude && call.method().equals(method))
                .map(Call::params).toList();
    }

    /** Moi loi goi cua ca hai bot, theo thu tu. */
    public List<Call> all() {
        return List.copyOf(calls);
    }

    /** Quen cac loi goi cu va cac loi da xep. */
    public void forget() {
        calls.clear();
        refusals.clear();
    }

    /** Chu cua cac tin bot da gui, kem chat_id nguoi nhan: "987654: ...". */
    public List<String> sent() {
        return calls("sendMessage").stream().map(params -> params.get("chat_id") + ": " + params.get("text")).toList();
    }

    private void handle(HttpExchange exchange, boolean byClaude) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String method = path.substring(path.lastIndexOf('/') + 1);
        calls.add(new Call(byClaude, method, Arrays.stream(form.split("&"))
                .filter(pair -> !pair.isEmpty())
                .map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(pair -> decode(pair[0]), pair -> decode(pair[1])))));

        Answer answer = method.equals("getUpdates") ? nextUpdates() : refusals.getOrDefault(
                byClaude + method, new Answer(200, "{\"ok\":true,\"result\":" + result(method) + "}"));
        byte[] bytes = answer.body().getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(answer.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String result(String method) {
        return method.equals("getMe") ? "{\"id\":1,\"can_read_all_group_messages\":true}" : "true";
    }

    private Answer nextUpdates() {
        try {
            Answer next = updates.poll(longPoll.toMillis(), TimeUnit.MILLISECONDS);
            return next == null ? NOTHING_NEW : next;
        } catch (InterruptedException stopped) {
            return NOTHING_NEW;
        }
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    @Override
    public void close() {
        executor.shutdownNow();
        server.stop(0);
    }
}
