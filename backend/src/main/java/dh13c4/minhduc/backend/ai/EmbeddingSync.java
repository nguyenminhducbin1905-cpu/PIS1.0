package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.memory.MemoryChangedEvent;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Giu vector luon khop voi doan chu (SRS H5): luu Memory xong thi lam ngay, con lai (task, su kien, lan truoc hong) do
 * mot vong quet lam. Moi vong chi tim cac doan chua co vector dung, nen khong can noi nao khac bao cho no biet.
 *
 * <p>Chay tren mot luong rieng, khong chung voi bo lap lich nhac viec: AI cham hay tat khong duoc lam tre tin nhac. Mot
 * luong nen hai vong khong bao gio chay cung luc.
 */
@Slf4j
@Component
class EmbeddingSync {

    /** So doan moi loi goi: du nho de CPU may ban lam xong trong gio han. */
    private static final int BATCH = 32;
    private static final Duration BATCH_WITHIN = Duration.ofMinutes(1);

    private final PassageStore passages;
    private final AiWorker worker;
    private final boolean enabled;
    private final Duration interval;
    private final ScheduledExecutorService thread =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("embedding-sync").daemon().factory());
    private boolean failing;

    EmbeddingSync(
            PassageStore passages,
            AiWorker worker,
            @Value("${app.ai.embedding.enabled}") boolean enabled,
            @Value("${app.ai.embedding.interval}") Duration interval) {
        this.passages = passages;
        this.worker = worker;
        this.enabled = enabled;
        this.interval = interval;
    }

    @EventListener(ApplicationReadyEvent.class)
    void start() {
        if (enabled) {
            thread.scheduleWithFixedDelay(this::sweep, 0, interval.toMillis(), TimeUnit.MILLISECONDS);
        }
    }

    /** Sau khi transaction luu Memory da xong: worker khong bao gio duoc goi trong transaction. */
    @TransactionalEventListener
    void memoryChanged(MemoryChangedEvent event) {
        soon();
    }

    /** Quet ngay, khong doi toi vong sau. */
    void soon() {
        if (enabled) {
            thread.execute(this::sweep);
        }
    }

    /** Mot vong. Hong thi vong sau lam tiep; chi ghi log lan dau hong, de AI tat ca dem khong day log. */
    void sweep() {
        try {
            List<PassageStore.Waiting> waiting = passages.waiting();
            for (int from = 0; from < waiting.size(); from += BATCH) {
                List<PassageStore.Waiting> batch = waiting.subList(from, Math.min(from + BATCH, waiting.size()));
                passages.save(batch,
                        worker.embed(batch.stream().map(PassageStore.Waiting::content).toList(), BATCH_WITHIN));
            }
            if (!waiting.isEmpty()) {
                log.info("Da doi {} doan chu thanh vector", waiting.size());
            }
            failing = false;
        } catch (RuntimeException problem) {
            if (!failing) {
                log.warn("Chua doi duoc doan chu thanh vector, vong sau thu lai", problem);
            }
            failing = true;
        }
    }

    @PreDestroy
    void stop() {
        thread.shutdownNow();
    }
}
