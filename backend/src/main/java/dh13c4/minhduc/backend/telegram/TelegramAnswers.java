package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.today.AgendaTasks;
import dh13c4.minhduc.backend.today.TodayRules;
import dh13c4.minhduc.backend.today.TodayService;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Doc du lieu cho tung lenh Telegram (SRS TG1) bang dung cac service cua web, nen hai noi khong the lech luat: /homnay,
 * /tre lay tu trang Hom nay ({@link TodayService}); /tuan lay tu agenda cua trang Lich ({@link EventService},
 * {@link AgendaTasks}).
 */
@Service
class TelegramAnswers {

    private final TodayService todayService;
    private final EventService eventService;
    private final AgendaTasks agendaTasks;
    private final OwnerAccount owner;
    private final Clock clock;

    TelegramAnswers(
            TodayService todayService,
            EventService eventService,
            AgendaTasks agendaTasks,
            OwnerAccount owner,
            Clock clock) {
        this.todayService = todayService;
        this.eventService = eventService;
        this.agendaTasks = agendaTasks;
        this.owner = owner;
        this.clock = clock;
    }

    String answer(TelegramCommand command) {
        return asOwner(() -> switch (command) {
            case TODAY -> TelegramMessages.today(todayService.today());
            case OVERDUE -> TelegramMessages.overdue(todayService.today());
            case NEXT_DAYS -> nextDays();
        });
    }

    /** 7 ngay toi cua T5 (today + 1 den today + 7), doc theo ngay nhu trang Lich de co ca su kien. */
    private String nextDays() {
        LocalDate today = LocalDate.now(clock.withZone(owner.zone()));
        return TelegramMessages.nextDays(agendaTasks.withDueTasks(
                eventService.agenda(today.plusDays(1), today.plusDays(TodayRules.NEXT_DAYS))));
    }

    /**
     * Cac service lay mui gio theo tai khoan dang dang nhap. Tin da duoc kiem la cua chu (TG2), nen trong luc tra loi
     * luong nay la chu dang dang nhap; xong thi bo ngay.
     */
    private String asOwner(Supplier<String> action) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(owner.username(), null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
