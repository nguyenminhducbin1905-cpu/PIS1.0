package dh13c4.minhduc.backend.instance;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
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

/** Ten moi truong cho thanh dau trang web (SRS D7); can dang nhap. Cau hinh test dat ten la "test". */
@SpringBootTest
@AutoConfigureMockMvc
class InstanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    @Test
    void aCopyThatIsNotTheServerSaysItsName() throws Exception {
        mockMvc.perform(get("/api/instance")
                        .header(HttpHeaders.AUTHORIZATION, authorizationHeader(mockMvc, adminUsername, adminPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("test"));
    }

    @Test
    void theNameNeedsAToken() throws Exception {
        mockMvc.perform(get("/api/instance")).andExpect(status().isUnauthorized());
    }
}
