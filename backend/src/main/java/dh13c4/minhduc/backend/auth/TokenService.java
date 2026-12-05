package dh13c4.minhduc.backend.auth;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Phat the dang nhap (JWT ky HS256). Chi mang ten tai khoan (sub) va thoi han. */
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final Duration ttl;

    public TokenService(JwtEncoder jwtEncoder, @Value("${app.auth.jwt-ttl-days}") long ttlDays) {
        this.jwtEncoder = jwtEncoder;
        this.ttl = Duration.ofDays(ttlDays);
    }

    public LoginResponse issue(String username) {
        // JWT luu thoi gian theo giay, cat bo phan le de gia tri tra ve khop voi gia tri trong the.
        Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(ttl);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(username)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        // Phai chi ro HS256, neu khong encoder se thu RS256 va bao loi khong tim thay khoa.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new LoginResponse(token, expiresAt);
    }
}
