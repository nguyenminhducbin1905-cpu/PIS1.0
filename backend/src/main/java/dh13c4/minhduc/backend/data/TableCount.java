package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotNull;

public record TableCount(
        @NotNull String name,
        @NotNull Integer count) {
}
