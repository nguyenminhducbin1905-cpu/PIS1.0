package dh13c4.minhduc.backend.reminder;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Bo lap lich nhac viec (SRS R12): mot luong, quet theo app.reminder.poll-interval, lan sau bat dau khi lan truoc xong
 * (fixedDelay) nen khong co hai vong gui cung luc. Tat bang app.reminder.scheduler.enabled=false (luon tat khi chay
 * test; test goi thang {@link ReminderDispatcher} voi dong ho co dinh). Loi ca vong (vi du CSDL chet) thi Spring ghi
 * log va vong sau thu lai; khi do moc quet thanh cong khong duoc cap nhat.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.reminder.scheduler.enabled", havingValue = "true")
public class ReminderScheduler {

    private final ReminderDispatcher dispatcher;
    private final Clock clock;

    public ReminderScheduler(ReminderDispatcher dispatcher, Clock clock) {
        this.dispatcher = dispatcher;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.reminder.poll-interval}", initialDelayString = "PT10S")
    public void scan() {
        dispatcher.dispatchDue(clock.instant());
    }
}
