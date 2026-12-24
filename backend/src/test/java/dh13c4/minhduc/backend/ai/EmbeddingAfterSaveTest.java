package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.memory.MemoryCreateRequest;
import dh13c4.minhduc.backend.memory.MemoryResponse;
import dh13c4.minhduc.backend.memory.MemoryService;
import dh13c4.minhduc.backend.memory.MemorySource;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Luu Memory xong thi tim duoc ngay, khong doi vong quet sau (SRS H5): vong quet dat cach nhau mot gio nen chi co loi
 * bao tu MemoryService moi lam ra vector. KHONG chay trong transaction cua test, vi loi bao chi den khi transaction da
 * xong.
 */
@SpringBootTest(properties = {"app.ai.embedding.enabled=true", "app.ai.embedding.interval=1h"})
class EmbeddingAfterSaveTest {

    private static final Duration PATIENCE = Duration.ofSeconds(10);

    private static FakeWorker worker;

    @DynamicPropertySource
    static void useTheFakeWorker(DynamicPropertyRegistry registry) throws IOException {
        worker = new FakeWorker();
        registry.add("app.ai.worker-url", worker::baseUrl);
    }

    @AfterAll
    static void stopWorker() {
        worker.close();
    }

    @Autowired
    private MemoryService memories;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aSavedMemoryGetsItsVectorRightAway() throws InterruptedException {
        MemoryResponse memory = memories.create(new MemoryCreateRequest("zz-vua luu", MemorySource.MANUAL));
        try {
            Instant deadline = Instant.now().plus(PATIENCE);
            while (vectorsOf(memory.id()) == 0 && Instant.now().isBefore(deadline)) {
                Thread.sleep(50);
            }
            assertThat(vectorsOf(memory.id())).isEqualTo(1);
        } finally {
            memories.delete(memory.id());
        }
        assertThat(vectorsOf(memory.id())).isZero();
    }

    private int vectorsOf(long memory) {
        return jdbc.queryForObject("select count(*) from ai.embedding where memory_id = ?", Integer.class, memory);
    }
}
