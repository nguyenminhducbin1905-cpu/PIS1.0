package dh13c4.minhduc.backend.suggestion;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Khung "PIS định nhắc" (SRS P7) qua DB that pis_test, trong transaction cua test (tu rollback). Dong ho co dinh o nam
 * 2032 de khong lan voi du lieu khac.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SuggestionControllerTest {

    private static final String BASE = "/api/suggestions";
    /** 01:00 gio Viet Nam ngay 15/07/2032, tuc la 18:00 UTC ngay 14/07: "hom nay" phai theo mui gio tai khoan. */
    private static final Instant NOW = Instant.parse("2032-07-14T18:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SuggestionRepository suggestions;

    @Autowired
    private OwnerAccount owner;

    @Autowired
    private AccountTimeZone accountTimeZone;

    @Autowired
    private Clock clock;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private LocalDate today;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        today = LocalDate.ofInstant(NOW, owner.zone());
    }

    @Test
    void onlyTodaysSuggestionsAreListedInTheChosenOrder() throws Exception {
        suggestion(today.minusDays(1), "Hôm qua");
        long first = suggestion(today, "Một");
        long second = suggestion(today, "Hai");
        suggestion(today.plusDays(1), "Ngày mai");

        String body = body();

        assertThat(ids(body)).containsExactly(first, second);
        assertThat(JsonPath.<List<String>>read(body, "$[*].message")).containsExactly("Một", "Hai");
        assertThat(JsonPath.<List<String>>read(body, "$[*].answer")).containsOnlyNulls();
    }

    @Test
    void aPressedButtonIsRememberedAndCanBeSwitched() throws Exception {
        long id = suggestion(today, "Một");
        long other = suggestion(today, "Hai");

        api.post(BASE + "/" + id + "/answer", "{\"answer\":\"USEFUL\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.answer").value("USEFUL"));
        api.post(BASE + "/" + id + "/answer", "{\"answer\":\"DISMISSED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("DISMISSED"));

        assertThat(JsonPath.<List<String>>read(body(), "$[*].answer")).containsExactly("DISMISSED", null);
        assertThat(suggestions.findById(id).orElseThrow().getAnsweredAt()).isEqualTo(NOW);
        assertThat(suggestions.findById(other).orElseThrow().getAnsweredAt()).isNull();
    }

    /** De xuat het hieu luc khi het ngay (P6). */
    @Test
    void aSuggestionOfAnotherDayCannotBeAnswered() throws Exception {
        long yesterday = suggestion(today.minusDays(1), "Hôm qua");

        api.post(BASE + "/" + yesterday + "/answer", "{\"answer\":\"USEFUL\"}").andExpect(status().isConflict());

        assertThat(suggestions.findById(yesterday).orElseThrow().getAnswer()).isNull();
    }

    @Test
    void anUnknownSuggestionIs404() throws Exception {
        api.post(BASE + "/999999999/answer", "{\"answer\":\"USEFUL\"}").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"answer\":null}", "{\"answer\":\"DONE\"}"})
    void onlyTheTwoButtonsAreAccepted(String request) throws Exception {
        long id = suggestion(today, "Một");

        api.post(BASE + "/" + id + "/answer", request).andExpect(status().isBadRequest());
    }

    @Test
    void theListNeedsAToken() throws Exception {
        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
    }

    /** Tat giua ngay thi khung mat ngay, du de xuat sang nay van con trong CSDL (P2). */
    @Test
    void whenTurnedOffTheListIsEmpty() {
        suggestion(today, "Một");
        SuggestionSettings off = new SuggestionSettings("off", Set.of(), 7, 3, 3);

        assertThat(new SuggestionService(suggestions, off, accountTimeZone, clock).today()).isEmpty();
    }

    // ---- Ham phu ----

    private String body() throws Exception {
        return api.get(BASE).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static List<Long> ids(String body) {
        return JsonPath.<List<Number>>read(body, "$[*].id").stream().map(Number::longValue).toList();
    }

    private long suggestion(LocalDate day, String message) {
        Suggestion suggestion = new Suggestion();
        suggestion.setKind(SuggestionKind.BUSY_DAY);
        suggestion.setSituation("zz-test " + message);
        suggestion.setSuggestedOn(day);
        suggestion.setMessage(message);
        suggestion.setMode(SuggestionMode.SILENT);
        return suggestions.saveAndFlush(suggestion).getId();
    }

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }
}
