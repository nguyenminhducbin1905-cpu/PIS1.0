package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;

/** Mot nguon cua cau tra loi (SRS H4, BR-23): dung doan chu ma 4B da dua vao, de chu tu doi chieu. */
public record SourceResponse(@NotNull PassageKind kind, @NotNull String text) {

    static SourceResponse from(Passage passage) {
        return new SourceResponse(passage.kind(), passage.content());
    }
}
