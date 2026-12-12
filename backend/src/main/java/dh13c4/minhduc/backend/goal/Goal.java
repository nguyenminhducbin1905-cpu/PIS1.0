package dh13c4.minhduc.backend.goal;

import dh13c4.minhduc.backend.work.WorkStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Muc tieu (bang core.goal). Tien do khong luu cot, tinh bang Java (SRS R9). */
@Entity
@Table(name = "goal")
@Getter
@Setter
public class Goal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "goal_id")
    private Long id;

    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    private WorkStatus status = WorkStatus.ACTIVE;

    private LocalDate startDate;

    private LocalDate dueDate;

    private Instant completedAt;

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
