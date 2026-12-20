package dh13c4.minhduc.backend.data;

import org.springframework.http.HttpStatus;

/**
 * Ly do tu choi Xoa toan bo (SRS D8), tra trong truong "code" cua ProblemDetail. Ten ma la hop dong API voi giao dien.
 * Sai mat khau la 400, KHONG phai 401: 401 la loi phien dang nhap va lam giao dien dang xuat.
 */
public enum WipeRejection {
    WIPE_DISABLED(HttpStatus.CONFLICT),
    CONFIRMATION_MISMATCH(HttpStatus.BAD_REQUEST),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST);

    private final HttpStatus status;

    WipeRejection(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
