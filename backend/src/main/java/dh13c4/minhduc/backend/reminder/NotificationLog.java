package dh13c4.minhduc.backend.reminder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Mot dong nhat ky gui (bang core.notification_log): moi lan thu gui hoac bo qua mot nhac (SRS R12), va moi lan thu
 * gui tin buoi sang (SRS QG4, khong gan nhac nao), ghi mot dong.
 * Chi them, khong sua. Xoa nhac thi reminderId ve NULL, dong nhat ky van giu (A3). sentAt la thoi diem GHI dong
 * (ca dong FAILED, SKIPPED); ma gan tu Clock dung chung de test dung duoc dong ho co dinh, khong dua vao now() cua DB.
 */
@Entity
@Table(name = "notification_log")
@Getter
@Setter
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Long id;

    private Long reminderId;

    private String channel = "TELEGRAM";

    @Enumerated(EnumType.STRING)
    private NotificationType type = NotificationType.REMINDER;

    private String message;

    @Enumerated(EnumType.STRING)
    private NotificationStatus status;

    private Instant sentAt;
}
