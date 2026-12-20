package dh13c4.minhduc.backend.reminder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Thanh phan "reminderScheduler" cua /actuator/health (SRS R12, muc Giam sat bo lap lich). DOWN khi lan quet thanh
 * cong gan nhat cu hon 5 phut, de heartbeat bao ca khi app van chay ma bo lap lich ket. 5 phut dau sau khi khoi dong
 * van UP (chua kip quet). Bo lap lich tat bang cau hinh thi bean nay khong ton tai, nen health khong xet no.
 */
@Component
@ConditionalOnProperty(name = "app.reminder.scheduler.enabled", havingValue = "true")
public class ReminderSchedulerHealthIndicator implements HealthIndicator {

    static final Duration MAX_SCAN_AGE = Duration.ofMinutes(5);

    private final ReminderScanStatus scanStatus;
    private final Clock clock;
    private final Instant startedAt;

    ReminderSchedulerHealthIndicator(ReminderScanStatus scanStatus, Clock clock) {
        this.scanStatus = scanStatus;
        this.clock = clock;
        this.startedAt = clock.instant();
    }

    @Override
    public Health health() {
        return evaluate(clock.instant(), startedAt, scanStatus.lastSuccessfulScan());
    }

    /** Luat thuan, khong doc dong ho: moc quet cach now dung 5 phut van tinh la con moi. */
    static Health evaluate(Instant now, Instant startedAt, Optional<Instant> lastSuccessfulScan) {
        boolean recentScan = lastSuccessfulScan
                .map(scan -> !scan.plus(MAX_SCAN_AGE).isBefore(now))
                .orElse(false);
        boolean starting = !startedAt.plus(MAX_SCAN_AGE).isBefore(now);
        Health.Builder builder = recentScan || starting ? Health.up() : Health.down();
        if (!recentScan && starting) {
            builder.withDetail("note", "dang khoi dong, chua quet xong lan nao");
        }
        lastSuccessfulScan.ifPresent(scan -> builder.withDetail("lastSuccessfulScan", scan.toString()));
        return builder.build();
    }
}
