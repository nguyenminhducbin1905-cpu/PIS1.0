package dh13c4.minhduc.backend.auth;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record LoginResponse(@NotNull String accessToken, @NotNull Instant expiresAt) {
}
