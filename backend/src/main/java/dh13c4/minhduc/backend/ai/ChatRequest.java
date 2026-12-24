package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mot cau hoi cho tro ly. Gioi han do dai de cau hoi luon vua cua so ngu canh cua 4B (SRS H7). */
public record ChatRequest(@NotBlank @Size(max = MAX_LENGTH) String question) {

    static final int MAX_LENGTH = 500;
}
