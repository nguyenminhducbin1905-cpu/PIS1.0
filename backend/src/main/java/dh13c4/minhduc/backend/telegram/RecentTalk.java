package dh13c4.minhduc.backend.telegram;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * May cau vua tro chuyen (SRS QG7), de AI trong nha noi tiep duoc ma chu khong phai nhac lai tu dau. Chi mot cuoc cho
 * ca Telegram va web, vi chi co mot chu.
 *
 * <p>Chi nam trong bo nho: {@link #KEEP} khong noi gi, khoi dong lai, hoac Xoa toan bo la quen. Chi giu loi noi, khong
 * giu dieu doc tu so: 4B khong duoc thay so luc tro chuyen (QG6), nen cung khong the ke sai lich cua chu.
 */
@Component
public class RecentTalk {

    static final Duration KEEP = Duration.ofMinutes(30);
    static final int MOST_TURNS = 6;
    /** Tong so chu cua cac luot duoc giu: loi nhac cua 4B phai vua cua so ngu canh cua no. */
    static final int MOST_CHARS = 1_200;

    /** Mot luot: chu noi gi, PIS dap gi. */
    public record Turn(String owner, String pis) {

        private int length() {
            return owner.length() + pis.length();
        }
    }

    private final Clock clock;
    private final Deque<Turn> turns = new ArrayDeque<>();
    private Instant lastSaid = Instant.MIN;

    public RecentTalk(Clock clock) {
        this.clock = clock;
    }

    /** Cac luot con nho, cu truoc moi sau. */
    public synchronized List<Turn> turns() {
        if (lastSaid.isBefore(clock.instant().minus(KEEP))) {
            turns.clear();
        }
        return List.copyOf(turns);
    }

    public synchronized void add(String owner, String pis) {
        turns();
        turns.addLast(new Turn(owner, pis));
        lastSaid = clock.instant();
        while (turns.size() > MOST_TURNS
                || turns.size() > 1 && turns.stream().mapToInt(Turn::length).sum() > MOST_CHARS) {
            turns.removeFirst();
        }
    }

    public synchronized void clear() {
        turns.clear();
    }
}
