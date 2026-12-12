package dh13c4.minhduc.backend.project;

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

/** Du an (bang core.project), co the thuoc mot Goal (goalId rong = khong thuoc Goal nao). */
@Entity
@Table(name = "project")
@Getter
@Setter
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_id")
    private Long id;

    private Long goalId;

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
