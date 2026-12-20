package dh13c4.minhduc.backend.reminder;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    /** Dong nhat ky gan nhat cua mot nhac (de hien ly do loi cuoi tren banner). */
    Optional<NotificationLog> findFirstByReminderIdOrderBySentAtDescIdDesc(Long reminderId);
}
