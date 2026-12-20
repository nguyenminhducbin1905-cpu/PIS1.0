package dh13c4.minhduc.backend.user;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dong ho cua tai khoan: mot nguon "hom nay" va "bay gio" cho giao dien (SRS E2, R12). */
@RestController
@RequestMapping("/api/clock")
public class AccountClockController {

    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public AccountClockController(AccountTimeZone accountTimeZone, Clock clock) {
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    @GetMapping
    public AccountClockResponse now() {
        ZoneId zone = accountTimeZone.current();
        LocalDateTime now = LocalDateTime.now(clock.withZone(zone)).truncatedTo(ChronoUnit.MINUTES);
        return new AccountClockResponse(zone.getId(), now.toLocalDate(), now.toLocalTime());
    }
}
