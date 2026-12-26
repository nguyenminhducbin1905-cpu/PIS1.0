package dh13c4.minhduc.backend.deploy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * Luat cung cua ban that trong deploy/docker-compose.prod.yml. File do sua tay va chi chay tren may chu, nen sai mot
 * dong la khong ai hay: cong mo nham vuot qua ca tuong lua, worker noi duoc toi CSDL, hay AI hong keo PIS 1.0 theo.
 */
class ProdComposeTest {

    private static Map<String, Map<String, Object>> services;

    @BeforeAll
    static void load() throws IOException {
        Map<String, Map<String, Map<String, Object>>> compose =
                new Yaml().load(Files.readString(Path.of("..", "deploy", "docker-compose.prod.yml")));
        services = compose.get("services");
    }

    @Test
    void onlyTheAppPublishesAPortAndOnlyOnLoopback() {
        assertThat(services).containsOnlyKeys("db", "app", "worker");
        assertThat(services.get("app").get("ports")).isEqualTo(List.of("127.0.0.1:8080:8080"));
        assertThat(services.get("db")).doesNotContainKeys("ports", "network_mode");
        assertThat(services.get("worker")).doesNotContainKeys("ports", "network_mode");
    }

    @Test
    void theWorkerCannotReachTheDatabase() {
        assertThat(networks("worker")).doesNotContainAnyElementsOf(networks("db"));
        assertThat(networks("app")).containsAll(networks("db")).containsAll(networks("worker"));
    }

    /** Khoa Claude chi worker co, bi mat cua app thi worker khong co; chua co khoa thi worker van phai len (SRS H9, H10). */
    @Test
    void theAppAndTheWorkerNeverSeeEachOthersSecrets() {
        assertThat(services.get("db").get("env_file")).isEqualTo("app.env");
        assertThat(services.get("app").get("env_file")).isEqualTo("app.env");
        assertThat(services.get("worker").get("env_file"))
                .isEqualTo(List.of(Map.of("path", "worker.env", "required", false)));
    }

    @Test
    void theAppStartsWithoutTheWorker() {
        assertThat(services.get("app").get("depends_on"))
                .asInstanceOf(map(String.class, Object.class))
                .containsOnlyKeys("db");
    }

    /** Go sai mot ten o day thi tro ly bao "AI dang nghi" mai ma khong co loi nao khac. */
    @Test
    void theAppFindsTheWorkerAndTheWorkerFindsOllama() {
        assertThat(services.get("app").get("environment")).asInstanceOf(map(String.class, Object.class))
                .containsEntry("APP_AI_WORKER_URL", "http://worker:8000");
        assertThat(services.get("worker").get("environment")).asInstanceOf(map(String.class, Object.class))
                .containsEntry("OLLAMA_URL", "http://10.0.0.1:11434");
    }

    /** Service khong ghi "networks" thi Compose cho vao mang default. */
    @SuppressWarnings("unchecked")
    private static List<String> networks(String service) {
        return (List<String>) services.get(service).getOrDefault("networks", List.of("default"));
    }
}
