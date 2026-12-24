package dh13c4.minhduc.backend.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import dh13c4.minhduc.backend.instance.InstanceName;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** Dong ho cua PIS (SRS H8): binh thuong chay that, chi ban thuc nghiem duoc giu dung yen. */
class TimeConfigTest {

    private static final String EXPERIMENT_NOW = "2026-12-16T09:00:00+07:00";

    private final TimeConfig config = new TimeConfig();

    @Test
    void theClockRunsWhenNothingIsSet() {
        assertThat(config.clock("", new InstanceName("server"))).isEqualTo(Clock.systemUTC());
    }

    @Test
    void theExperimentCopyStandsStillAtTheMomentOfTheQuestions() {
        Clock clock = config.clock(EXPERIMENT_NOW, new InstanceName("exp"));

        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-16T02:00:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
    }

    @Test
    void theServerRefusesToStandStill() {
        assertThatIllegalStateException()
                .isThrownBy(() -> config.clock(EXPERIMENT_NOW, new InstanceName("server")))
                .withMessageContaining("app.fixed-clock");
    }
}
