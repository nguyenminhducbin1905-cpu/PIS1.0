package dh13c4.minhduc.backend.telegram;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.reminder.NotificationLog;
import dh13c4.minhduc.backend.reminder.NotificationLogRepository;
import dh13c4.minhduc.backend.reminder.NotificationStatus;
import dh13c4.minhduc.backend.reminder.NotificationType;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tin buoi sang (SRS QG4) qua DB that pis_test, trong transaction cua test (tu rollback): moi ngay dung mot tin, ke ca
 * khi app khoi dong lai; may bat muon thi gui bu toi 12 gio; gui loi thi cho 15 phut. Ngay thu o nam 2032 de khong lan
 * voi nhat ky khac.
 */
@SpringBootTest
@Transactional
class DailyBriefTest {

    private static final LocalDate DAY = LocalDate.of(2032, 7, 14);

    @Autowired
    private NotificationLogRepository logs;

    @Autowired
    private TelegramAnswers answers;

    @Autowired
    private OwnerAccount owner;

    private final List<String> sent = new ArrayList<>();
    private SendResult nextResult = SendResult.delivered();
    private int attempts;

    private DailyBrief brief(String at) {
        return new DailyBrief(text -> {
            attempts++;
            if (nextResult.isDelivered()) {
                sent.add(text);
            }
            return nextResult;
        }, logs, answers, owner, at);
    }

    private Instant at(LocalDate day, String time) {
        return day.atTime(LocalTime.parse(time)).atZone(owner.zone()).toInstant();
    }

    @Test
    void itIsSentOnceEachMorningEvenAfterARestart() {
        brief("07:00").sendIfDue(at(DAY, "06:59"));
        assertThat(sent).isEmpty();

        brief("07:00").sendIfDue(at(DAY, "07:00"));
        brief("07:00").sendIfDue(at(DAY, "07:01"));
        brief("07:00").sendIfDue(at(DAY, "11:59"));
        assertThat(sent).hasSize(1).first().asString().startsWith("Chào buổi sáng, cậu chủ. Hôm nay là ")
                .doesNotContain("hơi muộn");

        brief("07:00").sendIfDue(at(DAY.plusDays(1), "07:00"));
        assertThat(sent).hasSize(2);
    }

    @Test
    void wipingTheLogDoesNotSendItAgain() {
        DailyBrief brief = brief("07:00");
        brief.sendIfDue(at(DAY, "07:00"));
        logs.deleteAll();

        brief.sendIfDue(at(DAY, "07:01"));
        assertThat(sent).hasSize(1);

        brief.sendIfDue(at(DAY.plusDays(1), "07:00"));
        assertThat(sent).hasSize(2);
    }

    @Test
    void aComputerTurnedOnLateStillGetsItUntilNoon() {
        brief("07:00").sendIfDue(at(DAY, "11:59"));
        assertThat(sent).singleElement().asString().contains("Tôi báo hơi muộn, cậu thông cảm.");

        brief("07:00").sendIfDue(at(DAY.plusDays(1), "12:00"));
        assertThat(sent).hasSize(1);
    }

    @Test
    void aFailedAttemptIsLoggedAndTriedAgainAfterFifteenMinutes() {
        nextResult = SendResult.transientError("Hết thời gian chờ Telegram", null);
        DailyBrief brief = brief("07:00");
        brief.sendIfDue(at(DAY, "07:00"));
        brief.sendIfDue(at(DAY, "07:14"));
        assertThat(attempts).isEqualTo(1);

        nextResult = SendResult.delivered();
        brief.sendIfDue(at(DAY, "07:15"));
        brief.sendIfDue(at(DAY, "07:16"));
        assertThat(attempts).isEqualTo(2);

        List<NotificationLog> rows = logs.findAll().stream()
                .filter(log -> log.getType() == NotificationType.DAILY_BRIEF)
                .filter(log -> !log.getSentAt().isBefore(at(DAY, "00:00")))
                .toList();
        assertThat(rows).extracting(NotificationLog::getStatus)
                .containsExactlyInAnyOrder(NotificationStatus.FAILED, NotificationStatus.SENT);
        assertThat(rows).extracting(NotificationLog::getMessage)
                .containsExactlyInAnyOrder("Hết thời gian chờ Telegram", sent.getFirst());
        assertThat(rows).extracting(NotificationLog::getReminderId).containsOnlyNulls();
    }

    @Test
    void aReminderSentThisMorningDoesNotCount() {
        NotificationLog reminder = new NotificationLog();
        reminder.setStatus(NotificationStatus.SENT);
        reminder.setMessage("Thưa cậu, đừng quên: zz-test");
        reminder.setSentAt(at(DAY, "06:30"));
        logs.saveAndFlush(reminder);

        brief("07:00").sendIfDue(at(DAY, "07:00"));

        assertThat(sent).hasSize(1);
    }

    @Test
    void theTimeCanBeChangedOrTurnedOff() {
        brief("06:15").sendIfDue(at(DAY, "06:15"));
        assertThat(sent).hasSize(1);

        brief(" ").sendIfDue(at(DAY.plusDays(1), "07:00"));
        assertThat(sent).hasSize(1);
    }

    @Test
    void aWrongTimeStopsTheApp() {
        for (String wrong : List.of("7h", "25:00", "12:00", "19:30")) {
            assertThatThrownBy(() -> brief(wrong)).as(wrong)
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("APP_DAILY_BRIEF_AT");
        }
        assertThatCode(() -> brief("07:00")).doesNotThrowAnyException();
    }
}
