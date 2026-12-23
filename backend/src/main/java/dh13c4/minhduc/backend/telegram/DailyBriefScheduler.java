package dh13c4.minhduc.backend.telegram;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Moi vong quet (app.reminder.poll-interval) hoi {@link DailyBrief} xem toi gio gui tin buoi sang chua. Dung chung bo
 * lap lich mot luong voi nhac viec (ReminderScheduler bat @EnableScheduling), nen cung bat tat theo
 * app.reminder.scheduler.enabled va khong bao gio gui cung luc voi tin nhac.
 */
@Component
@ConditionalOnProperty(name = "app.reminder.scheduler.enabled", havingValue = "true")
class DailyBriefScheduler {

    private final DailyBrief brief;
    private final Clock clock;

    DailyBriefScheduler(DailyBrief brief, Clock clock) {
        this.brief = brief;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.reminder.poll-interval}", initialDelayString = "PT15S")
    void scan() {
        brief.sendIfDue(clock.instant());
    }
}
