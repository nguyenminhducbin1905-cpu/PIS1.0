package dh13c4.minhduc.backend.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/** Mot lan Hoi Claude (bang ai.claude_request, SRS H9): da gui dung nhung gi, Claude tra loi sao, ton bao nhieu. */
@Entity
@Table(name = "claude_request", schema = "ai")
@Getter
@Setter
public class ClaudeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "claude_request_id")
    private Long id;

    private String question;

    private String context;

    @Enumerated(EnumType.STRING)
    private ClaudeStatus status;

    private String answer;

    private boolean answerCut;

    private String model;

    private Integer tokensIn;

    private Integer tokensOut;

    private BigDecimal usd;

    @Enumerated(EnumType.STRING)
    private ClaudeFailure failure;

    private String failureDetail;

    private Instant createdAt;

    private Instant sentAt;

    private Instant finishedAt;

    /** Dung doan chu Claude nhan: du lieu truoc, cau hoi sau, nhu 10 viec kho da do o buoc 3. */
    String content() {
        return content(context, question);
    }

    static String content(String context, String question) {
        return context + "\n\n" + question;
    }
}
