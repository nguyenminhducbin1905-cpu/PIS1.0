package dh13c4.minhduc.backend.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Dung chung cho moi test can dang nhap: dung request dang nhap va lay gia tri header Authorization. */
public final class TestAuth {

    private TestAuth() {
    }

    public static MockHttpServletRequestBuilder loginRequest(String username, String password) {
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + escape(username) + "\",\"password\":\"" + escape(password) + "\"}");
    }

    /** Dang nhap that va tra ve gia tri cho header Authorization, dang "Bearer <token>". */
    public static String authorizationHeader(MockMvc mockMvc, String username, String password) throws Exception {
        String body = mockMvc.perform(loginRequest(username, password))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return "Bearer " + JsonPath.<String>read(body, "$.accessToken");
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
