package dh13c4.minhduc.backend.ai;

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
 * Nhat ky mot cau hoi co hoi AI (bang ai.ai_log, SRS H11): de do toc do va biet AI hay hong vi gi. KHONG co cau hoi hay
 * cau tra loi. Chi them, khong sua.
 */
@Entity
@Table(name = "ai_log", schema = "ai")
@Getter
@Setter
public class AiLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ai_log_id")
    private Long id;

    private Instant askedAt;

    @Enumerated(EnumType.STRING)
    private AiOutcome outcome;

    /** Cac ham da chay, vi du "AGENDA+SEARCH"; rong khi AI khong tra loi duoc. */
    private String functions;

    /** Rong khi chua goi duoc mo hinh lan nao. */
    private String model;

    private int modelCalls;

    private int tokensIn;

    private int tokensOut;

    /** Tu luc nhan cau hoi toi luc co cau tra loi. */
    private int durationMs;
}
