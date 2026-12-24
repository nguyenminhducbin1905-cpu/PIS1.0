package dh13c4.minhduc.backend.common;

import dh13c4.minhduc.backend.ai.AiUnavailableException;
import dh13c4.minhduc.backend.data.DataWipeRejectedException;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Doi loi nghiep vu thanh phan hoi chuan RFC 9457 (ProblemDetail), them truong "code" de giao dien hien dung
 * ly do. Cac loi khac (400, 404, 401) giu nguyen cach tra ve hien co: giao dien chi can ma trang thai.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(WorkTransitionException.class)
    ProblemDetail handleWorkTransition(WorkTransitionException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setProperty("code", exception.code().name());
        return problem;
    }

    /** Xoa toan bo bi tu choi (SRS D8): 409 khi dang tat, 400 khi sai ten moi truong hoac mat khau. */
    @ExceptionHandler(DataWipeRejectedException.class)
    ProblemDetail handleWipeRejected(DataWipeRejectedException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(exception.code().status(), exception.getMessage());
        problem.setProperty("code", exception.code().name());
        return problem;
    }

    /** AI trong nha dang nghi, qua gio hay bao loi (SRS H7): 503, phan con lai cua PIS van chay. */
    @ExceptionHandler(AiUnavailableException.class)
    ProblemDetail handleAiUnavailable(AiUnavailableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, "AI trong nha khong tra loi duoc");
        problem.setProperty("code", exception.code());
        return problem;
    }
}
