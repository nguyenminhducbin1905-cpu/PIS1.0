package dh13c4.minhduc.backend.task;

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
import org.hibernate.annotations.CreationTimestamp;

/**
 * Mot lan doi han cua task (bang core.task_reschedule_history), SRS R10. Du lieu hanh vi cho L2B nen
 * khong bao gio sua; xoa theo task (ON DELETE CASCADE). V4 cam dong khong doi gi (old = new).
 */
@Entity
@Table(name = "task_reschedule_history")
@Getter
@Setter
public class TaskRescheduleHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reschedule_id")
    private Long id;

    private Long taskId;

    private Instant oldDueAt;

    private Instant newDueAt;

    private String reason;

    @Enumerated(EnumType.STRING)
    private RescheduleSource source = RescheduleSource.USER;

    @CreationTimestamp
    private Instant createdAt;
}
