package dh13c4.minhduc.backend.suggestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.mock.env.MockEnvironment;

/** Cau hinh de xuat chu dong (SRS P2, P4): mac dinh tat, gia tri sai thi app khong khoi dong. */
class SuggestionSettingsTest {

    /** Thieu bien la tat; ban thuc nghiem luon tat, du .env dang bat (P1, P2). */
    @Test
    void itIsOffUnlessTheOwnerTurnsItOn() throws IOException {
        assertThat(modeIn("application.properties", null)).isEqualTo("off");
        assertThat(modeIn("application.properties", "silent")).isEqualTo("silent");
        assertThat(modeIn("application-exp.properties", "silent")).isEqualTo("off");
    }

    @Test
    void blankIsOff() {
        assertThat(settings("", 7, 3, 3).mode()).isEqualTo(SuggestionMode.OFF);
        assertThat(settings(" ", 7, 3, 3).mode()).isEqualTo(SuggestionMode.OFF);
        assertThat(settings("off", 7, 3, 3).mode()).isEqualTo(SuggestionMode.OFF);
        assertThat(settings("silent", 7, 3, 3).mode()).isEqualTo(SuggestionMode.SILENT);
    }

    /** "on" la dot nhan (P9, P10), ban nay chua co: bao loi chu khong lang le chay nhu "silent". */
    @ParameterizedTest
    @ValueSource(strings = {"on", "true", "SILENT", "im lang"})
    void anyOtherModeStopsTheApp(String value) {
        assertThatThrownBy(() -> settings(value, 7, 3, 3))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_SUGGESTIONS")
                .hasMessageContaining("'" + value + "'");
    }

    @ParameterizedTest
    @CsvSource({
        "0, 3, 3, APP_SUGGESTION_BUSY_DAY_TASKS",
        "7, 0, 3, APP_SUGGESTION_POSTPONED_TIMES",
        "7, 3, -1, APP_SUGGESTION_OVERDUE_DAYS"
    })
    void aThresholdBelowOneStopsTheApp(int busyDayTasks, int postponedTimes, int overdueDays, String variable) {
        assertThatThrownBy(() -> settings("silent", busyDayTasks, postponedTimes, overdueDays))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining(variable);
    }

    private static String modeIn(String file, String variable) throws IOException {
        MockEnvironment environment = new MockEnvironment();
        if (variable != null) {
            environment.setProperty("APP_SUGGESTIONS", variable);
        }
        return environment.resolvePlaceholders(
                PropertiesLoaderUtils.loadProperties(new ClassPathResource(file)).getProperty("app.suggestion.mode"));
    }

    private static SuggestionSettings settings(String mode, int busyDayTasks, int postponedTimes, int overdueDays) {
        return new SuggestionSettings(mode, Set.of(), busyDayTasks, postponedTimes, overdueDays);
    }
}
