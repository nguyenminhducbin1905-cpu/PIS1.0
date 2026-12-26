package dh13c4.minhduc.backend.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Su kien lich don le (bang core.calendar_event). startAt, endAt la moc tuyet doi; endAt loai tru. Chi doi
 * tu gio dia phuong qua {@link EventTimes} (SRS E2). projectId, taskId doc lap sau khi luu (SRS E4).
 */
@Entity
@Table(name = "calendar_event")
@Getter
@Setter
public class CalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long id;

    private Long projectId;

    private Long taskId;

    private String title;

    private String description;

    private String location;

    /** Loi dan (SRS R13), hien trong tin nhac nen se len Telegram; khac voi mo ta. */
    private String reminderNote;

    private Instant startAt;

    private Instant endAt;

    @Column(name = "is_all_day")
    private boolean allDay;
}
