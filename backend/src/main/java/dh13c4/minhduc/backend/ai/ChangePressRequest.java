package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;

/** Chu bam mot nut cua ban nhap thay doi (SRS TG9). */
public record ChangePressRequest(@NotNull ChangeChoice.Action action) {
}
