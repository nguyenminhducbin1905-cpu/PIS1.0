package dh13c4.minhduc.backend.common;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Luat chung cua khoang ngay xem (from, to bao gom, theo mui gio tai khoan): agenda (SRS E6) va thong ke (S1) dung
 * chung de hai noi khong lech nhau.
 */
public final class DateRanges {

    /** Toi da so ngay mot lan xem (ca hai dau bao gom). */
    public static final int MAX_DAYS = 366;

    private DateRanges() {
    }

    /** to truoc from, hoac qua {@link #MAX_DAYS} ngay: 400. */
    public static void requireValid(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Ngay ket thuc cua khoang xem phai tu ngay bat dau tro di");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Khoang xem toi da " + MAX_DAYS + " ngay");
        }
    }
}
