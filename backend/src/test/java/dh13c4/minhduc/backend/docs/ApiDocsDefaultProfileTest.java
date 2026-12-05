package dh13c4.minhduc.backend.docs;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Khong co profile dev (nhu ban that): tai lieu API va Swagger UI phai bi khoa. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiDocsDefaultProfileTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiDocsRequireTokenWithoutDevProfile() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerUiRequiresTokenWithoutDevProfile() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isUnauthorized());
    }
}
