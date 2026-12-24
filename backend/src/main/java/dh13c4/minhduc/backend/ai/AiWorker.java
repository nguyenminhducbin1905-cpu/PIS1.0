package dh13c4.minhduc.backend.ai;

import java.io.IOException;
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

    /** calls rong khi 4B tra loi sai khuon. */
    record Routed(List<RoutedCall> calls, String model, int tokensIn, int tokensOut) {
    }

    private record RouteRequest(String question, List<String> projects, double timeoutSeconds) {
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
        String body = JSON.writeValueAsString(new RouteRequest(question, projects, within.toMillis() / 1000.0));
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/internal/route"))
                .timeout(within.plus(GRACE))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = send(request);
        return switch (response.statusCode()) {
            case 200 -> JSON.readValue(response.body(), Routed.class);
            case 503 -> throw new AiUnavailableException(AiOutcome.OFFLINE, "Worker khong noi duoc Ollama");
            case 504 -> throw new AiUnavailableException(AiOutcome.TIMEOUT, "Ollama tra loi qua cham");
            default -> throw new AiUnavailableException(
                    AiOutcome.FAILED, "Worker bao loi " + response.statusCode() + ", xem log worker");
        };
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpConnectTimeoutException notThere) {
            throw offline(notThere);
        } catch (HttpTimeoutException tooSlow) {
            throw new AiUnavailableException(AiOutcome.TIMEOUT, "Worker tra loi qua cham");
        } catch (IOException notThere) {
            throw offline(notThere);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException(AiOutcome.FAILED, "Bi ngat khi goi worker");
        }
    }

    private static AiUnavailableException offline(IOException error) {
        return new AiUnavailableException(
                AiOutcome.OFFLINE, "Khong noi duoc worker (" + error.getClass().getSimpleName() + ")");
    }
}
