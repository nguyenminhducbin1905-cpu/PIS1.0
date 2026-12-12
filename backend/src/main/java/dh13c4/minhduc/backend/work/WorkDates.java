package dh13c4.minhduc.backend.work;

import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Kiem tra chung cho Goal va Project (khop CHECK due_date >= start_date); sai thi 400. */
public final class WorkDates {

    private WorkDates() {
    }

    public static void requireOrdered(LocalDate startDate, LocalDate dueDate) {
        if (startDate != null && dueDate != null && dueDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngay ket thuc phai tu ngay bat dau tro di");
        }
    }
}
