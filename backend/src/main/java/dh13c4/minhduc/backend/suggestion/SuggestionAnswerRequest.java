package dh13c4.minhduc.backend.suggestion;

import jakarta.validation.constraints.NotNull;

/** Nut chu vua bam (SRS P7). */
public record SuggestionAnswerRequest(@NotNull SuggestionAnswer answer) {
}
