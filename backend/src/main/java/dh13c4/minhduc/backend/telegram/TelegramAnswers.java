package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.today.AgendaTasks;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayRules;
import dh13c4.minhduc.backend.today.TodayService;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Doc du lieu cho tung lenh Telegram (SRS TG1), cau xa giao (QG3) va tin buoi sang (QG4) bang dung cac service cua web,
 * nen hai noi khong the lech luat: hom nay va viec tre lay tu trang Hom nay ({@link TodayService}); cac ngay toi lay tu
 * agenda cua trang Lich ({@link EventService}, {@link AgendaTasks}). Trang Tro ly dung chung phan nay (QG5).
 */
@Service
public class TelegramAnswers {

    private final TodayService todayService;
    private final EventService eventService;
    private final AgendaTasks agendaTasks;
    private final RecentTalk recentTalk;
    private final OwnerAccount owner;
    private final Clock clock;
    /** De ke chuyen cuoi va cau do lan luot. Bat dau tu mot so bat ky, nen khoi dong lai khong nghe lai chuyen cu. */
    private final AtomicInteger told;

    TelegramAnswers(
            TodayService todayService,
            EventService eventService,
            AgendaTasks agendaTasks,
            RecentTalk recentTalk,
            OwnerAccount owner,
            Clock clock) {
        this.todayService = todayService;
        this.eventService = eventService;
        this.agendaTasks = agendaTasks;
        this.recentTalk = recentTalk;
        this.owner = owner;
        this.clock = clock;
        this.told = new AtomicInteger(clock.instant().hashCode());
    }

    /** @param questions truyen vao chu khong tiem: no dung lai chinh lop nay (QG5), tiem vao thi thanh vong */
    BotAnswer answer(TelegramAsk ask, QuestionAnswers questions) {
        return asOwner(() -> reply(ask).map(BotAnswer::withoutAi)
                .or(() -> Optional.ofNullable(ask.text()).map(questions::answer)))
                .orElseGet(() -> BotAnswer.withoutAi(ButlerMessages.notUnderstood()));
    }

    /** Chu bam mot nut trong nhom (TG8): cung lam voi tu cach chu, vi ban xem truoc doc du lieu cua chu. */
    String pressed(Press press, ClaudeButtons buttons) {
        return asOwner(() -> buttons.pressed(press));
    }

    /** Chu bam nut cua mot ban nhap thay doi (TG9). */
    Optional<BotAnswer> changed(Press press, QuestionAnswers questions) {
        return asOwner(() -> questions.changed(press));
    }

    /** Chu goi Claude bang loi trong nhom (TG10). */
    String called(String question, long messageId, ClaudeButtons buttons) {
        return asOwner(() -> buttons.called(question, messageId));
    }

    /**
     * Cau tra loi khong can AI cho trang Tro ly (QG5): ca tin la mot lenh hoac mot cau xa giao thi tra loi y nhu bot,
     * con lai thi rong. Luong goi phai dang dang nhap.
     */
    public Optional<String> withoutAi(String text) {
        return reply(TelegramAsk.of(text));
    }

    /** Tin buoi sang (QG4). */
    String morning(boolean late) {
        return asOwner(() -> ButlerMessages.morning(todayService.today(), late));
    }

    private Optional<String> reply(TelegramAsk ask) {
        if (ask.command() != null) {
            return Optional.of(report(ask.command()));
        }
        if (ask.claude() != null) {
            return Optional.of(ButlerMessages.HOW_TO_CALL_CLAUDE);
        }
        return Optional.ofNullable(ask.talk()).map(talk -> smallTalk(talk, ask.text()));
    }

    private String report(TelegramCommand command) {
        return switch (command) {
            case TODAY -> TelegramMessages.today(todayService.today());
            case OVERDUE -> TelegramMessages.overdue(todayService.today());
            case NEXT_DAYS -> nextDays();
        };
    }

    /** 7 ngay toi cua T5 (today + 1 den today + 7), doc theo ngay nhu trang Lich de co ca su kien. */
    private String nextDays() {
        LocalDate today = LocalDate.now(clock.withZone(owner.zone()));
        return TelegramMessages.nextDays(agenda(today.plusDays(1), today.plusDays(TodayRules.NEXT_DAYS)));
    }

    private String smallTalk(SmallTalk talk, String said) {
        TodayResponse page = todayService.today();
        LocalDate nextDay = ButlerMessages.nextMorning(page);
        String reply = ButlerMessages.reply(
                talk, page, agenda(nextDay, nextDay).days().getFirst(), told.getAndIncrement());
        // Chi nho dong dau: cac dong sau la dieu doc tu so (ButlerMessages).
        recentTalk.add(said, reply.lines().findFirst().orElse(reply));
        return reply;
    }

    private AgendaResponse agenda(LocalDate from, LocalDate to) {
        return agendaTasks.withDueTasks(eventService.agenda(from, to));
    }

    /**
     * Cac service lay mui gio theo tai khoan dang dang nhap. Tin da duoc kiem la cua chu (TG2), nen trong luc tra loi
     * luong nay la chu dang dang nhap; xong thi bo ngay.
     */
    private <T> T asOwner(Supplier<T> action) {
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
