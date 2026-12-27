package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.telegram.RecentTalk;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Goi AI worker (SRS H10): noi duy nhat Java gui du lieu cho AI. Moi kieu hong deu thanh {@link
 * AiUnavailableException}. Khong ghi log noi dung cau hoi.
 */
@Component
class AiWorker {

    /** Mot loi goi trong phieu, dung nhu 4B viet; chua kiem. */
    record RoutedCall(String fn, String project, String keyword) {
    }

    /** calls rong khi 4B tra loi sai khuon. need: dieu duoc hoi 4B viet lai co dau. */
    record Routed(List<RoutedCall> calls, String need, String model, int tokensIn, int tokensOut) {
    }

    record Written(String answer, String model, int tokensIn, int tokensOut) {
    }

    /** kind: TALK, GENERAL, REQUEST hoac UNKNOWN; reply chi dung duoc voi hai loai dau. */
    record Talked(String kind, String reply, String model, int tokensIn, int tokensOut) {
    }

    /**
     * Claude da tra loi, hoac worker noi ro vi sao khong. failure rong la co cau tra loi; answerCut: bi cat vi het
     * token.
     *
     * @param detail loi nguyen van cua Claude, neu co
     */
    record Consulted(
            String answer, boolean answerCut, int tokensIn, int tokensOut, ClaudeFailure failure, String detail) {
    }

    private record Embedded(List<float[]> vectors) {
    }

    private record RouteRequest(String question, List<String> projects, double timeoutSeconds) {
    }

    private record AnswerRequest(String question, List<String> passages, String today, double timeoutSeconds) {
    }

    private record TalkRequest(
            String message, String accented, List<RecentTalk.Turn> turns, String now, double timeoutSeconds) {
    }

    private record EmbedRequest(List<String> texts, double timeoutSeconds) {
    }

    private record ConsultRequest(String content, String model, int maxTokens, double timeoutSeconds) {
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    /** Cho worker them chut de no kip tu bao qua gio, vi no biet ly do ro hon. */
    private static final Duration GRACE = Duration.ofSeconds(1);

    private final HttpClient http = HttpClient.newBuilder()
            // Mac dinh HttpClient xin len HTTP/2; uvicorn khong nhan va lam mat noi dung cua POST.
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(CONNECT_TIMEOUT)
            .build();
    private final String baseUrl;

    AiWorker(@Value("${app.ai.worker-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /** Hoi 4B dien phieu cho mot cau (SRS H1). within: phan gio han con lai. */
    Routed route(String question, List<String> projects, Duration within) {
        return post("/internal/route", new RouteRequest(question, projects, seconds(within)), within, Routed.class);
    }

    /** Nho 4B tra loi cau hoi chi bang cac doan duoc dua (SRS H6). today: vi co doan chi dung toi mot ngay nao do. */
    Written answer(String question, List<String> passages, String today, Duration within) {
        return post("/internal/answer", new AnswerRequest(question, passages, today, seconds(within)), within,
                Written.class);
    }

    /**
     * Nho 4B doc lai mot tin ma so khong co gi, va dap neu chu dang tro chuyen (SRS QG6). Khong dua dieu gi tu so.
     *
     * @param accented ban co dau cua tin, chi khi chu nhan khong dau; khong thi null
     */
    Talked talk(String message, String accented, List<RecentTalk.Turn> turns, String now, Duration within) {
        return post("/internal/talk", new TalkRequest(message, accented, turns, now, seconds(within)), within,
                Talked.class);
    }

    /** Doi tung doan chu thanh vector (SRS H5), theo dung thu tu. */
    List<float[]> embed(List<String> texts, Duration within) {
        return post("/internal/embeddings", new EmbedRequest(texts, seconds(within)), within, Embedded.class).vectors();
    }

    /** Gui cho Claude dung doan chu chu vua dong y (SRS H9), khong them khong bot. Chi {@link ClaudeService} goi. */
    Consulted claude(String content, String model, int maxTokens, Duration within) {
        return post("/internal/claude", new ConsultRequest(content, model, maxTokens, seconds(within)), within,
                Consulted.class);
    }

    private <T> T post(String path, Object body, Duration within, Class<T> type) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(within.plus(GRACE))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = send(request);
        return switch (response.statusCode()) {
            case 200 -> JSON.readValue(response.body(), type);
            case 503 -> throw new AiUnavailableException(AiOutcome.OFFLINE, "Worker khong noi duoc Ollama");
            case 504 -> throw new AiUnavailableException(AiOutcome.TIMEOUT, "Ollama tra loi qua cham");
            default -> throw new AiUnavailableException(
                    AiOutcome.FAILED, "Worker bao loi " + response.statusCode() + ", xem log worker");
        };
    }

    private static double seconds(Duration duration) {
        return duration.toMillis() / 1000.0;
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (ConnectException | HttpConnectTimeoutException notThere) {
            throw new AiUnavailableException(
                    AiOutcome.OFFLINE, "Khong noi duoc worker (" + notThere.getClass().getSimpleName() + ")");
        } catch (HttpTimeoutException tooSlow) {
            throw new AiUnavailableException(AiOutcome.TIMEOUT, "Worker tra loi qua cham");
        } catch (IOException broken) {
            // Da noi duoc roi moi dut: worker chet giua chung, khac voi worker dang tat (SRS H9: co the da ton tien).
            throw new AiUnavailableException(
                    AiOutcome.FAILED, "Mat lien lac voi worker giua chung (" + broken.getClass().getSimpleName() + ")");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException(AiOutcome.FAILED, "Bi ngat khi goi worker");
        }
    }
}
