package dh13c4.minhduc.backend.telegram;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.telegram.RecentTalk.Turn;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/** Nho may cau vua noi (SRS QG7): chi vai luot gan nhat, va im lang nua gio la quen. */
class RecentTalkTest {

    private static final class MovableClock extends Clock {

        private Instant now = Instant.parse("2032-07-14T03:00:00Z");

        private void pass(Duration time) {
            now = now.plus(time);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final MovableClock clock = new MovableClock();
    private final RecentTalk talk = new RecentTalk(clock);

    @Test
    void keepsTheLastTurnsInOrder() {
        for (int i = 1; i <= RecentTalk.MOST_TURNS + 2; i++) {
            talk.add("câu " + i, "đáp " + i);
        }

        assertThat(talk.turns()).hasSize(6).startsWith(new Turn("câu 3", "đáp 3")).endsWith(new Turn("câu 8", "đáp 8"));
    }

    @Test
    void halfAnHourOfSilenceEndsTheTalk() {
        talk.add("mệt quá", "Cậu nghỉ đi.");
        clock.pass(RecentTalk.KEEP);
        assertThat(talk.turns()).hasSize(1);

        clock.pass(Duration.ofSeconds(1));
        assertThat(talk.turns()).isEmpty();
    }

    @Test
    void theFirstMessageAfterTheSilenceDoesNotBringTheOldTalkBack() {
        talk.add("mệt quá", "Cậu nghỉ đi.");
        clock.pass(RecentTalk.KEEP.plusSeconds(1));

        talk.add("chào", "Chào cậu.");

        assertThat(talk.turns()).containsExactly(new Turn("chào", "Chào cậu."));
    }

    @Test
    void everyNewTurnKeepsTheTalkAlive() {
        talk.add("một", "1");
        clock.pass(Duration.ofMinutes(20));
        talk.add("hai", "2");
        clock.pass(Duration.ofMinutes(20));

        assertThat(talk.turns()).extracting(Turn::owner).containsExactly("một", "hai");
    }

    /** Loi nhac cua 4B phai vua cua so ngu canh cua no; nhung luot moi nhat thi luon giu, du dai. */
    @Test
    void longTurnsPushOutTheOldOnes() {
        talk.add("cũ", "đáp cũ");
        talk.add("a".repeat(500), "b".repeat(300));
        assertThat(talk.turns()).hasSize(2);

        talk.add("c".repeat(300), "d".repeat(100));
        assertThat(talk.turns()).extracting(turn -> turn.owner().charAt(0)).containsExactly('a', 'c');

        talk.add("e".repeat(1_000), "f".repeat(300));
        assertThat(talk.turns()).extracting(turn -> turn.owner().charAt(0)).containsExactly('e');
    }

    @Test
    void forgetsWhenAsked() {
        talk.add("mệt quá", "Cậu nghỉ đi.");

        talk.clear();

        assertThat(talk.turns()).isEmpty();
    }
}
