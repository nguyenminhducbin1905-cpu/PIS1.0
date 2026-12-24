package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.ai.PassageStore.Waiting;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

/**
 * Vector luon khop voi doan chu (SRS H5), voi worker gia va DB that pis_test. Ghi thang bang SQL, khong qua service:
 * vong quet phai thay moi thay doi, du no den tu dau.
 */
@SpringBootTest
@Transactional
class EmbeddingSyncTest {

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
    private EmbeddingSync embeddings;

    @Autowired
    private PassageStore passages;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void startWithNothingWaiting() {
        worker.reset();
        embeddings.sweep();
        assertThat(passages.waiting()).isEmpty();
        worker.forgetCalls();
    }

    @Test
    void aSweepWithNothingNewDoesNotCallTheWorker() {
        embeddings.sweep();

        assertThat(worker.asked()).isEmpty();
    }

    @Test
    void onlyWhatIsNewOrChangedIsSentAgain() {
        long task = insert("insert into core.task (title) values ('zz-viec') returning task_id");
        insert("insert into core.task (title) values ('zz-viec-khac') returning task_id");
        embeddings.sweep();
        assertThat(sent()).containsExactlyInAnyOrder("zz-viec", "zz-viec-khac");
        worker.forgetCalls();

        jdbc.update("update core.task set description = '  Mang theo thẻ.  ', priority = 1 where task_id = ?", task);
        embeddings.sweep();
        assertThat(sent()).containsExactly("zz-viec. Mang theo thẻ.");
        worker.forgetCalls();

        // Doi thu khong nam trong doan chu thi khong phai lam lai.
        jdbc.update("update core.task set priority = 2 where task_id = ?", task);
        embeddings.sweep();
        assertThat(worker.asked()).isEmpty();
    }

    @Test
    void anOldVectorIsNotUsedWhileTheNewOneIsMissing() {
        worker.similarity("zz-cu", 1);
        long memory = memory("zz-cu");
        embeddings.sweep();
        assertThat(similarityOf(memory)).isEqualTo(1.0);

        jdbc.update("update ai.memory set content = 'zz-moi' where memory_id = ?", memory);

        assertThat(similarityOf(memory)).isNull();
    }

    @Test
    void aPassageChangedWhileTheWorkerWasBusyWaitsForTheNextSweep() {
        long memory = memory("zz-truoc");
        List<Waiting> read = passages.waiting();
        List<float[]> vectors = worker(read);
        jdbc.update("update ai.memory set content = 'zz-sau' where memory_id = ?", memory);

        passages.save(read, vectors);

        assertThat(passages.waiting()).extracting(Waiting::content).containsExactly("zz-sau");
    }

    @Test
    void whenTheAiRestsTheNextSweepFinishesTheJob() {
        memory("zz-cho");
        worker.failWith(503);
        embeddings.sweep();
        assertThat(passages.waiting()).hasSize(1);

        worker.failWith(200);
        embeddings.sweep();

        assertThat(passages.waiting()).isEmpty();
    }

    @Test
    void manyPassagesAreSentInBatches() {
        IntStream.range(0, 33).forEach(index -> memory("zz-" + index));

        embeddings.sweep();

        assertThat(worker.asked()).extracting(call -> call.sent().size()).containsExactly(32, 1);
        assertThat(passages.waiting()).isEmpty();
    }

    @Test
    void rebuildingMakesEveryVectorAgain() {
        memory("zz-lam-lai");
        embeddings.sweep();
        PassageStore.Progress done = passages.progress();
        assertThat(done.ready()).isEqualTo(done.total()).isPositive();

        passages.deleteVectors();

        assertThat(passages.progress()).isEqualTo(new PassageStore.Progress(done.total(), 0));
        embeddings.sweep();
        assertThat(passages.progress()).isEqualTo(done);
    }

    /** Cau hinh C2 cua thuc nghiem tim ma khong co Memory (H8). */
    @Test
    void onlyTheAllowedKindsAreSearched() {
        long memory = memory("zz-rieng");
        insert("insert into core.task (title) values ('zz-viec') returning task_id");

        assertThat(found(Set.of(PassageKind.TASK, PassageKind.EVENT))).extracting(Passage::content)
                .contains("zz-viec").doesNotContain("zz-rieng");
        assertThat(found(Set.of(PassageKind.MEMORY))).extracting(Passage::id).contains(memory);
        assertThat(found(Set.of(PassageKind.MEMORY))).extracting(Passage::content).doesNotContain("zz-viec");
    }

    /** Mo ta task dai tuy y, con cua so ngu canh cua 4B thi khong (H7). */
    @Test
    void aLongDescriptionIsCut() {
        jdbc.update("insert into core.task (title, description) values ('zz-dai', ?)", "ă".repeat(5000));

        assertThat(passages.waiting()).singleElement()
                .satisfies(passage -> assertThat(passage.content()).hasSize(1000).startsWith("zz-dai. ăăă"));
    }

    private List<String> sent() {
        return worker.asked().stream().flatMap(call -> call.sent().stream()).toList();
    }

    private static List<float[]> worker(List<Waiting> passages) {
        return new AiWorker(worker.baseUrl()).embed(
                passages.stream().map(Waiting::content).toList(), Duration.ofSeconds(5));
    }

    private long memory(String content) {
        return insert("insert into ai.memory (content, source, created_at, updated_at)"
                + " values ('" + content + "', 'MANUAL', now(), now()) returning memory_id");
    }

    private long insert(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    /** Cac doan, kem do giong voi vector ma FakeWorker coi la cau dang tim. */
    private List<Passage> found(Set<PassageKind> kinds) {
        float[] query = new float[1024];
        query[0] = 1;
        return passages.all(kinds, query);
    }

    private Double similarityOf(long memory) {
        return found(Set.of(PassageKind.MEMORY)).stream()
                .filter(passage -> passage.id() == memory)
                .findFirst().orElseThrow().similarity();
    }
}
