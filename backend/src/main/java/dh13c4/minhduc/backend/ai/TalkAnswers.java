package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.AiWorker.Talked;
import dh13c4.minhduc.backend.telegram.RecentTalk;
import dh13c4.minhduc.backend.today.WorkText;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Tro chuyen (SRS QG6): phan tra so xong truoc, roi khi so khong co gi, hoac tin chi la mot loi ke, thi hoi 4B them mot
 * lan xem chu dang can gi. Cau hoi ve lich va viec van duoc tra loi y nhu cu. Luat chon va soat loi: {@link TalkRules}.
 */
@Slf4j
@Component
class TalkAnswers {

    /** Dong "Tôi hiểu" cua cau hoi chung: noi ro cau tra loi khong lay tu so (BR-23). */
    static final String GENERAL = "câu hỏi chung, tôi nói theo hiểu biết của mình chứ không lấy từ sổ";
    /** Dong dau la loi noi, dong sau la cach nhan: chi dong dau duoc nho lai cho luot sau. */
    static final String CANNOT = "Việc này tôi chưa làm được, thưa cậu.";
    static final String HOW_TO_ASK =
            "Tôi chỉ thêm, dời và nhắc khi cậu nhắn rõ, ví dụ: thêm lịch họp nhóm 15h thứ Ba, nhắc trước 30 phút.";
    /** Dap khi chu ke chuyen ma 4B khong viet duoc loi nao dung duoc. Doi theo phut, nhu cac cau xa giao (QG3). */
    static final List<String> LISTENING = List.of(
            "Vâng, tôi nghe đây, thưa cậu.", "Cậu kể tiếp đi, tôi vẫn nghe.", "Tôi vẫn ở đây, cậu chủ cứ nói.");
    /** 4B hay doc sai tin khong dau: "mk wifi la gi" thanh cau hoi ve chu "mk". Khong chac thi moi chu nhan lai. */
    static final String WRITE_MARKS = "Trong sổ không có gì về câu này. Nếu cậu hỏi chuyện chung thì nhắn lại có dấu"
            + " giúp tôi, chữ không dấu tôi hay đọc nhầm.";

    /** Nam PIS ra doi, 4B biet tu loi nhac nen duoc nhac toi. */
    private static final String BIRTH_YEAR = "2026";

    private final AiWorker worker;
    private final RecentTalk recentTalk;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;
    private final boolean enabled;

    /** @param enabled tat o ban thuc nghiem, de duong di cua cau hoi dung nhu luc do cho khoa luan (SRS H8) */
    TalkAnswers(
            AiWorker worker,
            RecentTalk recentTalk,
            AccountTimeZone accountTimeZone,
            Clock clock,
            @Value("${app.ai.talk-enabled}") boolean enabled) {
        this.worker = worker;
        this.recentTalk = recentTalk;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
        this.enabled = enabled;
    }

    /**
     * Loi dap khi chu dang tro chuyen; con lai thi tra dung fromTheBook.
     *
     * @param need dieu duoc hoi 4B viet lai co dau, co the rong
     */
    AnswerResponse insteadOf(AnswerResponse fromTheBook, String message, String need, AiRun run) {
        boolean withoutMarks = TalkRules.withoutMarks(message);
        String readable = withoutMarks && need != null ? need : message;
        List<RecentTalk.Turn> turns = recentTalk.turns();
        boolean nothingFound = fromTheBook.text().equals(WorkAnswers.UNKNOWN);
        boolean foundWhatWasAsked = !nothingFound && (fromTheBook.fn() == AiFunction.SEARCH
                || TalkRules.asksForAList(readable, !turns.isEmpty()));
        if (!enabled || foundWhatWasAsked || TalkRules.asksAboutTheBook(readable)) {
            return fromTheBook;
        }

        LocalDateTime local = LocalDateTime.now(clock.withZone(accountTimeZone.current()));
        String listening = LISTENING.get(local.getMinute() % LISTENING.size());
        String now = WorkText.time(local.toLocalTime()) + ", " + WorkText.day(local.toLocalDate());
        Talked talked;
        try {
            talked = worker.talk(message, withoutMarks ? need : null, turns, now, run.remaining());
        } catch (AiUnavailableException unavailable) {
            // Phan tra so da xong va dung: chi thieu cau tro chuyen thi khong bao loi ca cau hoi.
            log.warn("4B khong tro chuyen duoc: {} ({})", unavailable.outcome(), unavailable.getMessage());
            run.unfinished(unavailable.outcome());
            return fromTheBook;
        }
        run.add(talked.model(), talked.tokensIn(), talked.tokensOut());

        return switch (talked.kind()) {
            case "TALK" -> {
                String reply = TalkRules.talk(talked.reply(), turns, String.join(" ", message, now, BIRTH_YEAR));
                if (reply.isEmpty()) {
                    yield TalkRules.isAQuestion(readable) ? fromTheBook : say(message, listening);
                }
                yield say(message, reply);
            }
            case "GENERAL" -> {
                // Chu goi ten mot thu trong so ma phieu da co danh sach thi danh sach do dang tin hon loi khuyen.
                if (!nothingFound && (withoutMarks || TalkRules.namesSomething(readable))) {
                    yield fromTheBook;
                }
                if (withoutMarks) {
                    yield AnswerResponse.of(AiFunction.NONE, null, WRITE_MARKS);
                }
                String reply = TalkRules.general(talked.reply(), turns);
                yield reply.isEmpty()
                        ? fromTheBook
                        : AnswerResponse.of(AiFunction.NONE, GENERAL, remembered(message, reply));
            }
            case "REQUEST" -> {
                if (TalkRules.asksForSomethingToBeDone(readable)) {
                    // Phieu da chon SEARCH thi day la mot cau hoi, du noi kieu nho va: "gửi tôi địa chỉ email cô Hạnh".
                    yield fromTheBook.fn() == AiFunction.NONE
                            ? AnswerResponse.withoutAi(remembered(message, CANNOT) + "\n" + HOW_TO_ASK)
                            : fromTheBook;
                }
                // 4B hay coi ca loi ke la loi nho: "tối nay tôi ngủ sớm".
                yield nothingFound && !TalkRules.isAQuestion(readable) ? say(message, listening) : fromTheBook;
            }
            default -> fromTheBook;
        };
    }

    private AnswerResponse say(String message, String reply) {
        return AnswerResponse.withoutAi(remembered(message, reply));
    }

    private String remembered(String message, String reply) {
        recentTalk.add(message, reply);
        return reply;
    }
}
