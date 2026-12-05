package dh13c4.minhduc.backend.auth;

import java.time.Instant;

public record LoginResponse(String accessToken, Instant expiresAt) {
}
