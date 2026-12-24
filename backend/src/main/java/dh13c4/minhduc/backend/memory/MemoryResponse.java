package dh13c4.minhduc.backend.memory;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record MemoryResponse(
        @NotNull Long id,
        @NotNull String content,
        @NotNull MemorySource source,
        @NotNull Instant createdAt,
        @NotNull Instant updatedAt) {

    static MemoryResponse from(Memory memory) {
        return new MemoryResponse(memory.getId(), memory.getContent(), memory.getSource(), memory.getCreatedAt(),
                memory.getUpdatedAt());
    }
}
