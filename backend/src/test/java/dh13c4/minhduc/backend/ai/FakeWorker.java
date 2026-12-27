package dh13c4.minhduc.backend.ai;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dh13c4.minhduc.backend.telegram.RecentTalk;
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
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import tools.jackson.databind.json.JsonMapper;

/**
 * Worker gia tren localhost (SRS H10): tra phieu va cau tra loi da xep san theo tung cau hoi, va ghi lai moi loi goi,
 * de dem so lan hoi 4B. Cau chua xep thi tra phieu NONE, va cau tra loi hay loi tro chuyen la khong biet.
 */
final class FakeWorker implements AutoCloseable {

    /**
     * Mot loi goi da nhan. sent: ten Project (route), cac doan (answer) hoac cac doan chu can doi (embeddings).
     * upgrade: header Upgrade, phai rong vi uvicorn khong nhan HTTP/2.
     */
    record Asked(
            String path, String question, List<String> sent, String today, double timeoutSeconds, String upgrade) {
    }

    /** Mot lan 4B duoc hoi xem chu co dang tro chuyen khong (SRS QG6). */
    record Talked(String message, String accented, List<RecentTalk.Turn> turns, String now) {
    }

    /** Mot lan worker duoc giao gui cho Claude (SRS H9). content: dung doan chu Claude se nhan. */
    record Consulted(String content, String model, Integer maxTokens, double timeoutSeconds) {
    }

    private record Body(
            String question,
            List<String> projects,
            List<String> passages,
            List<String> texts,
            String today,
            String message,
            String accented,
            List<RecentTalk.Turn> turns,
            String now,
            String content,
            String model,
            Integer maxTokens,
            double timeoutSeconds) {

        private List<String> sent() {
            return projects != null ? projects : passages != null ? passages : texts;
        }
    }

    static final String ROUTE = "/internal/route";
    static final String ANSWER = "/internal/answer";
    static final String TALK = "/internal/talk";
    static final String EMBEDDINGS = "/internal/embeddings";
    static final String CLAUDE = "/internal/claude";

    static final String CLAUDE_ANSWER = """
            {"answer":"Làm việc A trước.","answerCut":false,"tokensIn":2000,"tokensOut":1500,"failure":null,"detail":null}""";

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int DIMENSIONS = 1024;

    private final HttpServer server;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final Map<String, String> slips = new ConcurrentHashMap<>();
    private final Map<String, String> needs = new ConcurrentHashMap<>();
    private final Map<String, String> answers = new ConcurrentHashMap<>();
    private final Map<String, String> talks = new ConcurrentHashMap<>();
    private final Map<String, Double> similarities = new ConcurrentHashMap<>();
    private final List<Asked> asked = new CopyOnWriteArrayList<>();
    private final List<Talked> talked = new CopyOnWriteArrayList<>();
    private final List<Consulted> consulted = new CopyOnWriteArrayList<>();
    private volatile String claude = CLAUDE_ANSWER;
    private volatile int status = 200;
    private volatile int answerStatus = 200;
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

    /** Dieu duoc hoi 4B viet lai co dau trong phieu cua mot cau. */
    void need(String question, String need) {
        needs.put(question, need);
    }

    /** Loai va loi dap khi 4B duoc hoi mot tin co phai tro chuyen khong. Chua xep thi la UNKNOWN. */
    void talk(String message, String kind, String reply) {
        talks.put(message, "{\"kind\":\"" + kind + "\",\"reply\":\"" + reply + "\"");
    }

    /** Cau tra loi 4B se viet cho mot cau hoi. */
    void answer(String question, String answer) {
        answers.put(question, answer);
    }

    /**
     * Vector cua mot doan chu, noi bang do giong cua no voi cau dang tim: dat tu khoa la 1 va moi doan mot do giong.
     * Doan chua dat thi khong giong gi (0).
     */
    void similarity(String text, double similarity) {
        similarities.put(text, similarity);
    }

    /** JSON worker se tra khi duoc giao gui cho Claude; null thi worker chet giua chung, khong tra gi. */
    void claude(String reply) {
        claude = reply;
    }

    void failWith(int newStatus) {
        status = newStatus;
    }

    /** Chi hong luc viet cau tra loi hay loi tro chuyen: phieu va vector van xong. */
    void failAnswersWith(int newStatus) {
        answerStatus = newStatus;
    }

    void delay(Duration newDelay) {
        delay = newDelay;
    }

    /** Quen cac loi goi cu, giu cac cau da xep. */
    void forgetCalls() {
        asked.clear();
        talked.clear();
    }

    /** Quen het cac cau da xep, loi va loi goi cu. */
    void reset() {
        consulted.clear();
        claude = CLAUDE_ANSWER;
        slips.clear();
        needs.clear();
        answers.clear();
        talks.clear();
        talked.clear();
        similarities.clear();
        asked.clear();
        status = 200;
        answerStatus = 200;
        delay = Duration.ZERO;
    }

    List<Asked> asked() {
        return List.copyOf(asked);
    }

    List<Talked> talked() {
        return List.copyOf(talked);
    }

    List<Consulted> consulted() {
        return List.copyOf(consulted);
    }

    List<Asked> asked(String path) {
        return asked.stream().filter(call -> call.path().equals(path)).toList();
    }

    /** Cac cau 4B da phai dien phieu. */
    List<String> questions() {
        return asked(ROUTE).stream().map(Asked::question).toList();
    }

    private void handle(HttpExchange exchange) throws IOException {
        Body body = JSON.readValue(exchange.getRequestBody().readAllBytes(), Body.class);
        String path = exchange.getRequestURI().getPath();
        if (path.equals(CLAUDE)) {
            consulted.add(new Consulted(body.content(), body.model(), body.maxTokens(), body.timeoutSeconds()));
        } else {
            asked.add(new Asked(path, body.question(), body.sent(), body.today(), body.timeoutSeconds(),
                    exchange.getRequestHeaders().getFirst("Upgrade")));
            if (path.equals(TALK)) {
                talked.add(new Talked(body.message(), body.accented(), body.turns(), body.now()));
            }
        }
        try {
            Thread.sleep(delay);
        } catch (InterruptedException stopped) {
            return;
        }
        if (path.equals(CLAUDE) && claude == null) {
            exchange.close();
            return;
        }
        int code = (path.equals(ANSWER) || path.equals(TALK)) && status == 200 ? answerStatus : status;
        String reply = code == 200 ? reply(path, body) : "{\"detail\":\"loi gia\"}";
        byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private String reply(String path, Body body) {
        String cost = ",\"model\":\"mo-hinh-gia\",\"tokensIn\":1000,\"tokensOut\":20}";
        return switch (path) {
            case ROUTE -> "{\"calls\":" + slips.getOrDefault(body.question(), "[{\"fn\":\"NONE\"}]") + ",\"need\":"
                    + JSON.writeValueAsString(needs.get(body.question())) + cost;
            case ANSWER -> "{\"answer\":\"" + answers.getOrDefault(body.question(), WorkAnswers.UNKNOWN) + "\""
                    + cost;
            case TALK -> talks.getOrDefault(body.message(), "{\"kind\":\"UNKNOWN\",\"reply\":\"\"") + cost;
            case EMBEDDINGS -> "{\"vectors\":"
                    + body.texts().stream().map(this::vector).collect(Collectors.joining(",", "[", "]")) + "}";
            case CLAUDE -> claude;
            default -> throw new IllegalArgumentException(path);
        };
    }

    /** Hai so dau quyet dinh do giong (cosine) voi vector [1,0,0...]; cac so con lai la 0. */
    private String vector(String text) {
        double similarity = similarities.getOrDefault(text, 0.0);
        return "[" + similarity + "," + Math.sqrt(1 - similarity * similarity)
                + IntStream.range(2, DIMENSIONS).mapToObj(index -> ",0").collect(Collectors.joining()) + "]";
    }

    @Override
    public void close() {
        executor.shutdownNow();
        server.stop(0);
    }
}
