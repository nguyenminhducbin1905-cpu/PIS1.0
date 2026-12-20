package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

/** Luat health cua bo lap lich (SRS R12, Giam sat bo lap lich): test thuan, khong Spring, khong CSDL. */
class ReminderSchedulerHealthIndicatorTest {

    private static final Instant NOW = Instant.parse("2026-12-21T03:00:00Z");
    private static final Instant STARTED_LONG_AGO = NOW.minus(Duration.ofHours(2));

    private static Status status(Instant startedAt, Instant lastScan) {
        return ReminderSchedulerHealthIndicator.evaluate(NOW, startedAt, Optional.ofNullable(lastScan)).getStatus();
    }

    @Test
    void recentScanIsUp() {
        assertThat(status(STARTED_LONG_AGO, NOW.minus(Duration.ofMinutes(1)))).isEqualTo(Status.UP);
    }

    @Test
    void scanExactlyFiveMinutesAgoIsStillUp() {
        assertThat(status(STARTED_LONG_AGO, NOW.minus(Duration.ofMinutes(5)))).isEqualTo(Status.UP);
    }

    @Test
    void scanOlderThanFiveMinutesIsDown() {
        assertThat(status(STARTED_LONG_AGO, NOW.minus(Duration.ofMinutes(5)).minusSeconds(1)))
                .isEqualTo(Status.DOWN);
    }

    @Test
    void noScanDuringFirstFiveMinutesIsUp() {
        assertThat(status(NOW.minus(Duration.ofMinutes(4)), null)).isEqualTo(Status.UP);
        assertThat(status(NOW.minus(Duration.ofMinutes(5)), null)).isEqualTo(Status.UP);
    }

    @Test
    void noScanAfterFiveMinutesIsDown() {
        assertThat(status(NOW.minus(Duration.ofMinutes(5)).minusSeconds(1), null)).isEqualTo(Status.DOWN);
    }

    @Test
    void detailsCarryLastScanButStatusIsTheContract() {
        Instant lastScan = NOW.minus(Duration.ofMinutes(2));
        Health health = ReminderSchedulerHealthIndicator.evaluate(NOW, STARTED_LONG_AGO, Optional.of(lastScan));
        assertThat(health.getDetails()).containsEntry("lastSuccessfulScan", lastScan.toString());
    }
}
