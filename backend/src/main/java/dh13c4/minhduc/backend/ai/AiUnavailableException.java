package dh13c4.minhduc.backend.ai;

/** AI khong tra loi duoc; ApiExceptionHandler doi thanh 503 kem ma AI_OFFLINE, AI_TIMEOUT hoac AI_FAILED (SRS H7). */
public class AiUnavailableException extends RuntimeException {

    private final AiOutcome outcome;

    public AiUnavailableException(AiOutcome outcome, String reason) {
        super(reason);
        this.outcome = outcome;
    }

    AiOutcome outcome() {
        return outcome;
    }

    /** Ma cho giao dien. */
    public String code() {
        return "AI_" + outcome;
    }
}
