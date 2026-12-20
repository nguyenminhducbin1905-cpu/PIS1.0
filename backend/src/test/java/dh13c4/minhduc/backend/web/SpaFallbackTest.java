package dh13c4.minhduc.backend.web;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Ban chay mot cong (SpaWebConfig + SecurityConfig), khong co profile dev nhu ban that.
 * Giao dien la file mau trong src/test/resources/static (index.html, assets/test.js), khong phai ban Vite build.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SpaFallbackTest {

    /** Dau hieu trong index.html mau: thay chuoi nay nghia la may chu da tra trang giao dien. */
    private static final String INDEX_MARKER = "pis-test-index";
    private static final String ONE_YEAR = "max-age=31536000";

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    @Test
    void rootForwardsToIndexWithoutToken() throws Exception {
        // MockMvc khong chay forward that; chi kiem trang chao mung cua Spring Boot chuyen sang index.html.
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getForwardedUrl()).endsWith("index.html"));
    }

    @Test
    void indexIsServedWithNoCache() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(INDEX_MARKER)))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-cache")));
    }

    @Test
    void appRouteReturnsIndexWithoutToken() throws Exception {
        mockMvc.perform(get("/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString(INDEX_MARKER)))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-cache")));
    }

    @Test
    void nestedAppRouteReturnsIndex() throws Exception {
        mockMvc.perform(get("/tasks/123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(INDEX_MARKER)));
    }

    @Test
    void assetIsServedWithLongCache() throws Exception {
        mockMvc.perform(get("/assets/test.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("pis-test-asset")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString(ONE_YEAR)));
    }

    @Test
    void missingAssetIsNotFoundNotIndex() throws Exception {
        // Tra HTML thay cho file JS se lam trinh duyet hien trang trang ma khong bao loi ro rang.
        mockMvc.perform(get("/assets/khong-co.js"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(INDEX_MARKER))));
    }

    @Test
    void missingFileWithExtensionIsNotFoundNotIndex() throws Exception {
        mockMvc.perform(get("/khong-co.png"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(INDEX_MARKER))));
    }

    @Test
    void nestedUnknownApiPathWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/a/b"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownApiPathWithTokenIsNotFoundNotIndex() throws Exception {
        String authorization = authorizationHeader(mockMvc, adminUsername, adminPassword);
        mockMvc.perform(get("/api/khong-ton-tai").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(INDEX_MARKER))));
    }

    @Test
    void nonGetOutsideApiWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(post("/tasks"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthIsPublicAndShowsOnlyStatus() throws Exception {
        // Heartbeat goi duong nay khong token (SRS R12): chi duoc thay status, khong lo thanh phan hay chi tiet.
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void healthWithTokenShowsComponents() throws Exception {
        String authorization = authorizationHeader(mockMvc, adminUsername, adminPassword);
        mockMvc.perform(get("/actuator/health").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                // Health gom CSDL va dung luong dia (mac dinh cua Spring Boot, SRS R12).
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.diskSpace.status").value("UP"))
                // Cau hinh test tat bo lap lich nen health khong xet no.
                .andExpect(jsonPath("$.components.reminderScheduler").doesNotExist());
    }

    @Test
    void otherActuatorPathsRequireToken() throws Exception {
        mockMvc.perform(get("/actuator"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health/db"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/actuator/health"))
                .andExpect(status().isUnauthorized());
    }
}
