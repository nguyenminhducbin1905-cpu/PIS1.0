package dh13c4.minhduc.backend.support;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Goi API co token trong test tich hop: gom cac ham get, post, put, delete kem header Authorization
 * de cac test controller moi khong phai chep lai doan nay.
 */
public final class ApiCalls {

    private final MockMvc mockMvc;
    private final String authorization;

    public ApiCalls(MockMvc mockMvc, String authorization) {
        this.mockMvc = mockMvc;
        this.authorization = authorization;
    }

    public ResultActions get(String path) throws Exception {
        return mockMvc.perform(authed(MockMvcRequestBuilders.get(path)));
    }

    public ResultActions delete(String path) throws Exception {
        return mockMvc.perform(authed(MockMvcRequestBuilders.delete(path)));
    }

    /** json rong thi gui khong kem than (cac hanh dong nhu cancel, reopen). */
    public ResultActions post(String path, String json) throws Exception {
        MockHttpServletRequestBuilder request = authed(MockMvcRequestBuilders.post(path));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    public ResultActions put(String path, String json) throws Exception {
        return mockMvc.perform(authed(MockMvcRequestBuilders.put(path))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, authorization);
    }
}
