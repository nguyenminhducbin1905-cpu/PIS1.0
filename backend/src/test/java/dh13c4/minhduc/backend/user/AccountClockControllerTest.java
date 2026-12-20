package dh13c4.minhduc.backend.user;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

/** Dong ho cua tai khoan (SRS E2, R12): mui gio la app_user.timezone, gio tinh den phut; can dang nhap. */
@SpringBootTest
@AutoConfigureMockMvc
class AccountClockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository users;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    @Test
    void clockUsesTheAccountTimeZone() throws Exception {
        String timezone = users.findByUsername(adminUsername).orElseThrow().getTimezone();

        mockMvc.perform(get("/api/clock")
                        .header(HttpHeaders.AUTHORIZATION, authorizationHeader(mockMvc, adminUsername, adminPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value(timezone))
                .andExpect(jsonPath("$.today").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}")))
                .andExpect(jsonPath("$.now").value(matchesPattern("\\d{2}:\\d{2}(:00)?")));
    }

    @Test
    void clockNeedsAToken() throws Exception {
        mockMvc.perform(get("/api/clock")).andExpect(status().isUnauthorized());
    }
}
