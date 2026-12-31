package dh13c4.minhduc.backend.suggestion;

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

/**
 * Mot de xuat cua mot buoi sang (bang core.suggestion, SRS P12). situation la tinh huong ma {@link SuggestionRules}
 * dung de khong nhac lai trong thoi gian nghi (P6); message la dung cau da hien. answer rong la chu khong bam.
 */
@Entity
@Table(name = "suggestion")
@Getter
@Setter
public class Suggestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "suggestion_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    private SuggestionKind kind;

    private String situation;

    /** Ngay theo mui gio tai khoan. */
    private LocalDate suggestedOn;

    private String message;

    @Enumerated(EnumType.STRING)
    private SuggestionMode mode;

    private Long taskId;

    private Long eventId;

    private Long otherEventId;

    @Enumerated(EnumType.STRING)
    private SuggestionAnswer answer;

    private Instant answeredAt;
}
