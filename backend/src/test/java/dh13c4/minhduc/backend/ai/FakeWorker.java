package dh13c4.minhduc.backend.ai;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import tools.jackson.databind.json.JsonMapper;

/**
 * Worker gia tren localhost (SRS H10): tra phieu da xep san theo tung cau hoi va ghi lai moi loi goi, de dem so lan hoi
 * 4B. Cau chua xep thi tra phieu NONE.
 */
final class FakeWorker implements AutoCloseable {

    /** Mot loi goi da nhan. upgrade: header Upgrade, phai rong vi uvicorn khong nhan HTTP/2. */
    record Asked(String path, String question, List<String> projects, double timeoutSeconds, String upgrade) {
    }

    private record Body(String question, List<String> projects, double timeoutSeconds) {
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, String> slips = new ConcurrentHashMap<>();
    private final List<Asked> asked = new CopyOnWriteArrayList<>();
    private volatile int status = 200;
    private volatile Duration delay = Duration.ZERO;

    FakeWorker() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(executor);
        server.createContext("/", this::handle);
        server.start();
    }

    String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Cau hoi (da viet du chu viet tat) va mang calls 4B se tra, vi du [{"fn":"AGENDA","project":null}]. */
    void slip(String question, String calls) {
        slips.put(question, calls);
    }

    void failWith(int newStatus) {
        status = newStatus;
    }

    void delay(Duration newDelay) {
        delay = newDelay;
    }

    /** Quen het cac cau da xep, loi va loi goi cu. */
    void reset() {
        slips.clear();
        asked.clear();
        status = 200;
        delay = Duration.ZERO;
    }

    List<Asked> asked() {
        return List.copyOf(asked);
    }

    List<String> questions() {
        return asked.stream().map(Asked::question).toList();
    }

    private void handle(HttpExchange exchange) throws IOException {
        Body body = JSON.readValue(exchange.getRequestBody().readAllBytes(), Body.class);
        asked.add(new Asked(exchange.getRequestURI().getPath(), body.question(), body.projects(),
                body.timeoutSeconds(), exchange.getRequestHeaders().getFirst("Upgrade")));
        try {
            Thread.sleep(delay);
        } catch (InterruptedException stopped) {
            return;
        }
        String reply = status == 200
                ? "{\"calls\":" + slips.getOrDefault(body.question(), "[{\"fn\":\"NONE\"}]")
                        + ",\"model\":\"mo-hinh-gia\",\"tokensIn\":1000,\"tokensOut\":20}"
                : "{\"detail\":\"loi gia\"}";
        byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
        server.stop(0);
    }
}
