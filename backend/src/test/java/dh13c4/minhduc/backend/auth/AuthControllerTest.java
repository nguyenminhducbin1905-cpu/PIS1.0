package dh13c4.minhduc.backend.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Chay tren chinh PostgreSQL dev (cung .env). AdminSeeder da tao tai khoan chu
 * luc khoi dong context, nen test dang nhap bang ten va mat khau trong .env.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    /** Duong dan khong ton tai: 404 nghia la yeu cau da qua duoc lop bao mat. */
    private static final String UNKNOWN_PATH = "/api/khong-ton-tai";

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    @Test
    void loginWithCorrectCredentialsReturnsToken() throws Exception {
        mockMvc.perform(login(adminUsername, adminPassword))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() throws Exception {
        mockMvc.perform(login(adminUsername, adminPassword + "-sai"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithUnknownUsernameIsUnauthorized() throws Exception {
        mockMvc.perform(login(adminUsername + "-khong-co", adminPassword))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithMissingFieldsIsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get(UNKNOWN_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithInvalidTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get(UNKNOWN_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer khong.phai.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithValidTokenPassesSecurity() throws Exception {
        mockMvc.perform(get(UNKNOWN_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + loginAndGetToken()))
                .andExpect(status().isNotFound());
    }

    private String loginAndGetToken() throws Exception {
        String body = mockMvc.perform(login(adminUsername, adminPassword))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private static MockHttpServletRequestBuilder login(String username, String password) {
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + escape(username) + "\",\"password\":\"" + escape(password) + "\"}");
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
