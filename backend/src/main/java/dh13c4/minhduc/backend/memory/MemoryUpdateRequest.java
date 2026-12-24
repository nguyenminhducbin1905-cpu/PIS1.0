package dh13c4.minhduc.backend.memory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Sua noi dung; nguon va ngay luu giu nguyen. */
public record MemoryUpdateRequest(@NotBlank @Size(max = 1000) String content) {
}
