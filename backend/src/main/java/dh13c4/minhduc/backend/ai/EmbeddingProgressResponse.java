package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.PassageStore.Progress;
import jakarta.validation.constraints.NotNull;

/** Phan tim theo nghia da san sang toi dau: total la moi Memory, task va su kien; ready la so muc da co vector dung. */
public record EmbeddingProgressResponse(@NotNull Integer total, @NotNull Integer ready) {

    static EmbeddingProgressResponse from(Progress progress) {
        return new EmbeddingProgressResponse(progress.total(), progress.ready());
    }
}
