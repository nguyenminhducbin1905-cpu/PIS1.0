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
 * Nhac viec (bang core.reminder), SRS R12. Gan dung mot task HOAC mot su kien (ck_reminder_target). Nam truong
 * trang thai gui (status, attempts, nextAttemptAt, finishedAt, skipReason) chi doi qua {@link #apply} voi ket qua
 * cua {@link ReminderRules}; remindAt la gio nhac goc, chi doi khi doi han task hoac doi gio su kien.
 */
@Entity
@Table(name = "reminder")
@Getter
@Setter
public class Reminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reminder_id")
    private Long id;

    private Long taskId;

    private Long eventId;

    private Instant remindAt;

    /** Co gia tri: nhac tu dong cua task, remindAt = han hien tai tru so phut nay. Rong: nhac gio tuyet doi. */
    private Integer minutesBeforeDue;

    private String channel = "TELEGRAM";

    @Enumerated(EnumType.STRING)
    private ReminderStatus status = ReminderStatus.PENDING;

    private int attempts;

    private Instant nextAttemptAt;

    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    private SkipReason skipReason;

    /** Nam truong do luat quan ly, de dua vao {@link ReminderRules}. */
    public ReminderRules.State state() {
        return new ReminderRules.State(status, attempts, nextAttemptAt, finishedAt, skipReason);
    }

    /** Ghi ket qua cua {@link ReminderRules}; la duong duy nhat doi trang thai gui. */
    public void apply(ReminderRules.State next) {
        this.status = next.status();
        this.attempts = next.attempts();
        this.nextAttemptAt = next.nextAttemptAt();
        this.finishedAt = next.finishedAt();
        this.skipReason = next.skipReason();
    }
}
