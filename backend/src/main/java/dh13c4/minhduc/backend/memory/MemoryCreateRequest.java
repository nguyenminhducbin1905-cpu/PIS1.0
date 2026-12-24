package dh13c4.minhduc.backend.memory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Memory moi. source: chu nhap tay hay luu tu o chat. */
public record MemoryCreateRequest(
        @NotBlank @Size(max = 1000) String content,
        @NotNull MemorySource source) {
}
