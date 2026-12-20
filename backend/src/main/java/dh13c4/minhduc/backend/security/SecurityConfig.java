package dh13c4.minhduc.backend.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    /** HS256 can khoa toi thieu 256 bit = 32 byte. */
    private static final int MIN_SECRET_BYTES = 32;

    /**
     * Bam mat khau bang BCrypt, hash co tien to {bcrypt} nen sau nay doi thuat toan
     * van doc duoc hash cu.
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Khoa ky JWT (doi xung): cung mot khoa de ky the va de kiem the. */
    @Bean
    SecretKey jwtSecretKey(@Value("${app.auth.jwt-secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "APP_JWT_SECRET trong .env phai dai it nhat " + MIN_SECRET_BYTES + " byte");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    /** Mac dinh Nimbus hieu RS256, nen phai khai bao ro HS256 de khop voi the da ky. */
    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, Environment environment) throws Exception {
        boolean dev = environment.acceptsProfiles(Profiles.of("dev"));

        http
                // API dung bearer token trong header, khong dung cookie nen khong can CSRF.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll();
                    // Spring chuyen loi (400, 404...) sang /error; neu /error cung bi khoa thi
                    // moi loi cua nguoi chua dang nhap deu bi doi thanh 401.
                    auth.requestMatchers("/error").permitAll();
                    if (dev) {
                        auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                    }
                    // Moi duong duoi /api (ke ca duong khong ton tai) can token, khong bao gio roi ve index.html.
                    auth.requestMatchers("/api/**").authenticated();
                    // Ban that (khong co profile dev): tai lieu API van khoa.
                    auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").authenticated();
                    // Ngoai le duy nhat cua actuator (SRS Bao mat API, R12): heartbeat goi GET /actuator/health khong token.
                    // Khong token chi thay status (management.endpoint.health.show-details=when-authorized). Moi duong
                    // actuator khac, ke ca /actuator/health/db, van can token.
                    auth.requestMatchers(HttpMethod.GET, "/actuator/health").permitAll();
                    auth.requestMatchers("/actuator/**").authenticated();
                    // Phan con lai la file tinh va duong cua giao dien React (SpaWebConfig): chi mo GET.
                    // Moi controller phai nam duoi /api; ApiPathConventionTest bao loi neu co controller lot ra ngoai.
                    auth.requestMatchers(HttpMethod.GET, "/**").permitAll();
                    auth.anyRequest().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        return http.build();
    }
}
