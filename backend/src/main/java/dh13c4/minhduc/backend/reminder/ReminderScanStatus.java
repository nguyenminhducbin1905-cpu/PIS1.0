package dh13c4.minhduc.backend.reminder;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

/**
 * Moc lan quet thanh cong gan nhat cua bo lap lich (SRS R12). "Thanh cong" la vong quet chay het, khong phai moi nhac
 * deu gui duoc. Lat 5.7 dua moc nay ra /actuator/health de heartbeat bao khi bo lap lich ket ma app van chay.
 */
@Component
public class ReminderScanStatus {

    private final AtomicReference<Instant> lastSuccessfulScan = new AtomicReference<>();

    void markScanSucceeded(Instant at) {
        lastSuccessfulScan.set(at);
    }

    public Optional<Instant> lastSuccessfulScan() {
        return Optional.ofNullable(lastSuccessfulScan.get());
    }
}
