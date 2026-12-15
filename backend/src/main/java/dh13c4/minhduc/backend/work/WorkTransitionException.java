package dh13c4.minhduc.backend.work;

/**
 * Xung dot voi luat nghiep vu (R2 den R9, chan lan nhau): tra 409 kem ma loi {@link ConflictCode}, xem
 * ApiExceptionHandler. Truong hop chua co ma rieng dung constructor chi co thong diep (ma CONFLICT).
 */
public class WorkTransitionException extends RuntimeException {

    private final ConflictCode code;

    public WorkTransitionException(String message) {
        this(ConflictCode.CONFLICT, message);
    }

    public WorkTransitionException(ConflictCode code, String message) {
        super(message);
        this.code = code;
    }

    public ConflictCode code() {
        return code;
    }
}
