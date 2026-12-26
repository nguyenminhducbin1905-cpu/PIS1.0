package dh13c4.minhduc.backend.task;

import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Convert;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

/**
 * Task (bang core.task). Lat A chi anh xa de tinh tien do Goal va Project; CRUD va luat
 * status/progress cua Task lam o lat B. Khoa ngoai la Long thuan (open-in-view tat).
 */
@Entity
@Table(name = "task")
@Getter
@Setter
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "task_id")
    private Long id;

    /** null = Inbox. */
    private Long projectId;

    private Long parentTaskId;

    private Long blockedByTaskId;

    private String title;

    private String description;

    /** Loi dan (SRS R13), hien trong tin nhac nen se len Telegram; khac voi mo ta. */
    private String reminderNote;

    @Enumerated(EnumType.STRING)
    private TaskStatus status = TaskStatus.TODO;

    @Convert(converter = PriorityConverter.class)
    private Priority priority = Priority.MEDIUM;

    /** Cot la smallint; giu int trong ma nhung bao Hibernate dung SMALLINT de validate khong lech kieu. */
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int progress;

    private Integer estimatedMinutes;

    private Integer actualMinutes;

    private Instant dueAt;

    private Instant completedAt;

    private Instant cancelledAt;

    /** Tag gan vao task (bang task_tag); nap theo SUBSELECT de danh sach khong bi N+1. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "task_tag", joinColumns = @JoinColumn(name = "task_id"))
    @Column(name = "tag_id")
    @Fetch(FetchMode.SUBSELECT)
    private Set<Long> tagIds = new LinkedHashSet<>();

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
