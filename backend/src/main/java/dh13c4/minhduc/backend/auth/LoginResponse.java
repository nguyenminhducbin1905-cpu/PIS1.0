package dh13c4.minhduc.backend.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record LoginResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String accessToken,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant expiresAt) {
}
