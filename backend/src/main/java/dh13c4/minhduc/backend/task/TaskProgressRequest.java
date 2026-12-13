package dh13c4.minhduc.backend.task;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Dat progress cua task la (luat R3). */
public record TaskProgressRequest(@NotNull @Min(0) @Max(100) Integer progress) {
}
