package dh13c4.minhduc.backend.data;

/** Xoa toan bo bi tu choi (SRS D8); ApiExceptionHandler doi thanh ProblemDetail kem ma {@link WipeRejection}. */
public class DataWipeRejectedException extends RuntimeException {

    private final WipeRejection code;

    public DataWipeRejectedException(WipeRejection code, String message) {
        super(message);
        this.code = code;
    }

    public WipeRejection code() {
        return code;
    }
}
