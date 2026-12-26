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
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Telegram gia tren localhost cho cac test nhan tin (SRS TG2 den TG7): getUpdates tra lan luot cac phan hoi da xep
 * san, het thi giu cau hoi toi da longPoll roi tra danh sach rong; moi loi goi deu duoc ghi lai. Khong can mang that.
 */
public final class FakeTelegram implements AutoCloseable {

    public static final String TOKEN = "123456789:AAHsecretTOKEN_value-xyz";
    public static final String OWNER = "987654";

    record Call(String method, Map<String, String> params) {
    }

    private record Answer(int status, String body) {
    }

    private static final Answer NOTHING_NEW = new Answer(200, "{\"ok\":true,\"result\":[]}");

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final LinkedBlockingQueue<Answer> updates = new LinkedBlockingQueue<>();
    private final List<Call> calls = new CopyOnWriteArrayList<>();
    private final Duration longPoll;

    public FakeTelegram(Duration longPoll) throws IOException {
        this.longPoll = longPoll;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(executor);
        server.createContext("/bot" + TOKEN + "/", this::handle);
        server.start();
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Xep san mot loat tin; moi tin la chatId va chu. updateId tang dan tu firstUpdateId. */
    public void receive(long firstUpdateId, String... chatIdsAndTexts) {
        StringBuilder items = new StringBuilder();
        for (int i = 0; i < chatIdsAndTexts.length; i += 2) {
            items.append(i == 0 ? "" : ",").append("""
                    {"update_id":%d,"message":{"chat":{"id":%s,"type":"private"},"text":"%s"}}"""
                    .formatted(firstUpdateId + i / 2, chatIdsAndTexts[i], chatIdsAndTexts[i + 1]));
        }
        updates.add(new Answer(200, "{\"ok\":true,\"result\":[" + items + "]}"));
    }

    /** Xep san mot phan hoi loi cho getUpdates. */
    void fail(int status, String body) {
        updates.add(new Answer(status, body));
    }

    public List<Map<String, String>> calls(String method) {
        return calls.stream().filter(call -> call.method().equals(method)).map(Call::params).toList();
    }

    /** Chu cua cac tin bot da gui, kem chat_id nguoi nhan: "987654: ...". */
    public List<String> sent() {
        return calls("sendMessage").stream().map(params -> params.get("chat_id") + ": " + params.get("text")).toList();
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String method = path.substring(path.lastIndexOf('/') + 1);
        calls.add(new Call(method, Arrays.stream(form.split("&"))
                .map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(pair -> decode(pair[0]), pair -> decode(pair[1])))));

        Answer answer = method.equals("getUpdates") ? nextUpdates() : new Answer(200, "{\"ok\":true,\"result\":true}");
        byte[] bytes = answer.body().getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(answer.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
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
