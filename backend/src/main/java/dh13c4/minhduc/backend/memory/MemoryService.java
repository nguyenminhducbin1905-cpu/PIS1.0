package dh13c4.minhduc.backend.memory;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MemoryService {

    private final MemoryRepository memories;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public MemoryService(MemoryRepository memories, ApplicationEventPublisher publisher, Clock clock) {
        this.memories = memories;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** Moi Memory, moi luu truoc. */
    @Transactional(readOnly = true)
    public List<MemoryResponse> list() {
        return memories.findAll(Sort.by(Sort.Direction.DESC, "createdAt", "id")).stream()
                .map(MemoryResponse::from)
                .toList();
    }

    @Transactional
    public MemoryResponse create(MemoryCreateRequest request) {
        Instant now = clock.instant();
        Memory memory = new Memory();
        memory.setContent(request.content().strip());
        memory.setSource(request.source());
        memory.setCreatedAt(now);
        memory.setUpdatedAt(now);
        return saved(memory);
    }

    @Transactional
    public MemoryResponse update(Long id, MemoryUpdateRequest request) {
        Memory memory = find(id);
        memory.setContent(request.content().strip());
        memory.setUpdatedAt(clock.instant());
        return saved(memory);
    }

    /** Xoa Memory: DB xoa luon vector cua no trong cung transaction (ON DELETE CASCADE, BR-25). */
    @Transactional
    public void delete(Long id) {
        memories.delete(find(id));
    }

    private MemoryResponse saved(Memory memory) {
        publisher.publishEvent(new MemoryChangedEvent());
        return MemoryResponse.from(memories.save(memory));
    }

    private Memory find(Long id) {
        return memories.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay Memory " + id));
    }
}
