package dh13c4.minhduc.backend.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Luoi an toan cho luat "mo GET cho phan ngoai /api" trong SecurityConfig: controller nao lo dat ngoai /api
 * (vi du /export/...) se cong khai voi GET ma khong ai hay. Test duyet moi anh xa cua Spring MVC (khong co
 * profile dev, nhu ban that) va bao loi neu co duong khong bat dau bang /api/.
 * Actuator nam o bo anh xa rieng, da khoa bang luat /actuator/** (SpaFallbackTest kiem).
 */
@SpringBootTest
class ApiPathConventionTest {

    /** Ngoai le ghi tuong minh: trang loi cua Spring (da co luat rieng trong SecurityConfig). */
    private static final Set<String> ALLOWED_EXACT = Set.of("/error");

    /** Duong cua tai lieu API: bi khoa ngoai profile dev bang luat rieng trong SecurityConfig. */
    private static final List<String> ALLOWED_PREFIXES = List.of("/v3/api-docs", "/swagger-ui");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void everyControllerPathIsUnderApi() {
        List<String> outside = allPatterns().stream()
                .filter(path -> !path.startsWith("/api/"))
                .filter(path -> !ALLOWED_EXACT.contains(path))
                .filter(path -> ALLOWED_PREFIXES.stream().noneMatch(path::startsWith))
                .sorted()
                .toList();

        assertThat(outside)
                .as("Controller phai nam duoi /api/ (phan ngoai /api mo GET cong khai cho giao dien)")
                .isEmpty();
    }

    @Test
    void checkSeesTheRealControllers() {
        // Chong test rong: neu khong doc duoc anh xa nao thi test tren xanh vo nghia.
        assertThat(allPatterns()).contains("/api/auth/login", "/api/tasks", "/api/events/agenda");
    }

    private List<String> allPatterns() {
        return handlerMapping.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPatternValues().stream())
                .toList();
    }
}
