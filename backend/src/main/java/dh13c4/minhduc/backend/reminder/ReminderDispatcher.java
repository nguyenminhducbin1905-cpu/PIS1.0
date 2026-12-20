package dh13c4.minhduc.backend.reminder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Mot vong quet nhac den han (SRS R12). Moi nhac xu ly va bat loi RIENG, moi buoc CSDL mot transaction rieng (qua
 * {@link ReminderStore}), goi kenh gui NGOAI transaction. Loi bat ngo o mot nhac tinh la mot lan thu that bai (theo
 * lich thu lai, het luot thi FAILED "loi noi bo") va khong chan cac nhac sau. Het vong thi ghi moc quet thanh cong.
 * Khong tu doc dong ho: nhan "bay gio" tu noi goi, de test dung dong ho co dinh.
 */
@Slf4j
@Component
public class ReminderDispatcher {

    private final ReminderStore store;
    private final NotificationSender sender;
    private final ReminderScanStatus scanStatus;
    private final int batchSize;

    ReminderDispatcher(
            ReminderStore store,
            NotificationSender sender,
            ReminderScanStatus scanStatus,
            @Value("${app.reminder.batch-size}") int batchSize) {
        this.store = store;
        this.sender = sender;
        this.scanStatus = scanStatus;
        this.batchSize = batchSize;
    }

    public void dispatchDue(Instant now) {
        List<Long> dueIds = store.dueIds(now, batchSize);
        for (Long reminderId : dueIds) {
            try {
                dispatchOne(reminderId, now);
            } catch (RuntimeException error) {
                recordInternalError(reminderId, error, now);
            }
        }
        scanStatus.markScanSucceeded(now);
    }

    private void dispatchOne(Long reminderId, Instant now) {
        Optional<String> text = store.prepare(reminderId, now);
        if (text.isEmpty()) {
            return;
        }
        SendResult result = sender.send(text.get());
        store.recordAttempt(reminderId, result, text.get(), now);
    }

    /** Chi ghi ten loai loi, khong ghi thong diep: thong diep co the chua du lieu nhay cam (URL co token). */
    private void recordInternalError(Long reminderId, RuntimeException error, Instant now) {
        String detail = "Lỗi nội bộ: " + error.getClass().getSimpleName();
        log.warn("Nhac {}: {}", reminderId, detail);
        try {
            store.recordAttempt(reminderId, SendResult.internalError(detail), null, now);
        } catch (RuntimeException again) {
            log.error("Nhac {}: khong ghi duoc lan thu ({})", reminderId, again.getClass().getSimpleName());
        }
    }
}
