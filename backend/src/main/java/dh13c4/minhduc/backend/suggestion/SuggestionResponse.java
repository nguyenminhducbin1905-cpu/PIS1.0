package dh13c4.minhduc.backend.suggestion;

import jakarta.validation.constraints.NotNull;

/** Mot dong cua khung "PIS định nhắc" (SRS P7). answer rong khi chu chua bam. */
public record SuggestionResponse(@NotNull Long id, @NotNull String message, SuggestionAnswer answer) {

    static SuggestionResponse from(Suggestion suggestion) {
        return new SuggestionResponse(suggestion.getId(), suggestion.getMessage(), suggestion.getAnswer());
    }
}
