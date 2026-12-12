package dh13c4.minhduc.backend.work;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Chuyen trang thai khong hop le (luat R7, R8): tra 409. */
@ResponseStatus(HttpStatus.CONFLICT)
public class WorkTransitionException extends RuntimeException {

    public WorkTransitionException(String message) {
        super(message);
    }
}
