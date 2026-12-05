package dh13c4.minhduc.backend.tag;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chay tren PostgreSQL dev nhung nam trong mot transaction cua test va tu rollback
 * sau moi ca, nen khong de lai tag nao trong CSDL (dung ten zz-test-* de tranh trung du lieu that).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TagControllerTest {

    private static final String BASE = "/api/tags";
    private static final String NAME = "zz-test-tag";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private String authorization;

    @BeforeEach
    void login() throws Exception {
        authorization = authorizationHeader(mockMvc, adminUsername, adminPassword);
    }

    // ---- Luong CRUD co token ----

    @Test
    void createReadUpdateDeleteFlow() throws Exception {
        long id = createTag(NAME, "#3366FF");

        mockMvc.perform(authed(get(BASE + "/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(NAME))
                .andExpect(jsonPath("$.color").value("#3366FF"));

        mockMvc.perform(authed(get(BASE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '%s')]", NAME).isNotEmpty());

        // PUT thay toan bo: color null nghia la xoa mau.
        mockMvc.perform(authed(put(BASE + "/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(NAME + "-2", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(NAME + "-2"))
                .andExpect(jsonPath("$.color").doesNotExist());

        mockMvc.perform(authed(delete(BASE + "/" + id)))
                .andExpect(status().isNoContent());

        mockMvc.perform(authed(get(BASE + "/" + id)))
                .andExpect(status().isNotFound());
        mockMvc.perform(authed(delete(BASE + "/" + id)))
                .andExpect(status().isNotFound());
    }

    @Test
    void nameIsTrimmed() throws Exception {
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("  " + NAME + "  ", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(NAME));
    }

    // ---- Tên trùng (409) ----

    @Test
    void createWithExistingNameIsConflict() throws Exception {
        createTag(NAME, null);

        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(NAME, null)))
                .andExpect(status().isConflict());
    }

    @Test
    void updateToAnotherTagsNameIsConflict() throws Exception {
        createTag(NAME + "-a", null);
        long idB = createTag(NAME + "-b", null);

        mockMvc.perform(authed(put(BASE + "/" + idB)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(NAME + "-a", null)))
                .andExpect(status().isConflict());
    }

    @Test
    void updateKeepingOwnNameIsAllowed() throws Exception {
        long id = createTag(NAME, "#111111");

        mockMvc.perform(authed(put(BASE + "/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(NAME, "#222222")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("#222222"));
    }

    // ---- Dữ liệu sai (400) và không tồn tại (404) ----

    @Test
    void invalidInputIsBadRequest() throws Exception {
        // Mau khong dung dinh dang #RRGGBB.
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(NAME, "xanh")))
                .andExpect(status().isBadRequest());
        // Ten rong va ten chi co khoang trang.
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("", null)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("   ", null)))
                .andExpect(status().isBadRequest());
        // Ten dai hon 50 ky tu.
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson("a".repeat(51), null)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdIsNotFound() throws Exception {
        mockMvc.perform(authed(get(BASE + "/" + UNKNOWN_ID)))
                .andExpect(status().isNotFound());
        mockMvc.perform(authed(put(BASE + "/" + UNKNOWN_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(NAME, null)))
                .andExpect(status().isNotFound());
        mockMvc.perform(authed(delete(BASE + "/" + UNKNOWN_ID)))
                .andExpect(status().isNotFound());
    }

    // ---- Bao mat tren endpoint that ----

    @Test
    void requestsWithoutTokenAreUnauthorized() throws Exception {
        mockMvc.perform(get(BASE))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(tagJson(NAME, null)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithInvalidTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get(BASE).header(HttpHeaders.AUTHORIZATION, "Bearer khong.phai.jwt"))
                .andExpect(status().isUnauthorized());
    }

    // ---- Ham phu ----

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, authorization);
    }

    private long createTag(String name, String color) throws Exception {
        String body = mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(tagJson(name, color)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    /** Ten va mau trong test toan ky tu ASCII, khong can escape. */
    private static String tagJson(String name, String color) {
        String colorValue = color == null ? "null" : "\"" + color + "\"";
        return "{\"name\":\"" + name + "\",\"color\":" + colorValue + "}";
    }
}
