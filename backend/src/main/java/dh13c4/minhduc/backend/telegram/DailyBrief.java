package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.reminder.NotificationLog;
import dh13c4.minhduc.backend.reminder.NotificationLogRepository;
import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.NotificationStatus;
import dh13c4.minhduc.backend.reminder.NotificationType;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.suggestion.SuggestionScan;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Tin buoi sang (SRS QG4): moi ngay mot tin, tu gio hen toi truoc 12 gio, de may bat muon van bao duoc. Da gui hay chua
 * thi hoi nhat ky gui, nen app khoi dong lai khong gui lan hai. Gui loi thi lan sau thu lai, cach nhau it nhat
 * {@link #RETRY_AFTER}. Khong tu doc dong ho: nhan "bay gio" tu noi goi, nhu bo lap lich nhac viec. Ngay truoc khi soan
 * tin thi quet de xuat chu dong (SRS P3), nen hai viec cung gio va cung cach chay bu.
 */
@Slf4j
@Component
class DailyBrief {

    private static final LocalTime NOON = LocalTime.NOON;
    private static final Duration RETRY_AFTER = Duration.ofMinutes(15);
    /** Tre hon muc nay thi quan gia xin loi vi bao muon. */
    private static final Duration ON_TIME = Duration.ofMinutes(15);

    private final NotificationSender sender;
    private final NotificationLogRepository logs;
    private final TelegramAnswers answers;
    private final SuggestionScan suggestions;
    private final OwnerAccount owner;
    /** Gio hen theo mui gio tai khoan; null la tat. */
    private final LocalTime briefAt;
    /** Ngay da gui xong trong lan chay nay: khong gui lai du nhat ky khong ghi duoc hoac vua bi Xoa toan bo (D10). */
    private LocalDate sentOn;

    DailyBrief(
            NotificationSender sender,
            NotificationLogRepository logs,
            TelegramAnswers answers,
            SuggestionScan suggestions,
            OwnerAccount owner,
            @Value("${app.telegram.daily-brief-at}") String briefAt) {
        this.sender = sender;
        this.logs = logs;
        this.answers = answers;
        this.suggestions = suggestions;
        this.owner = owner;
        this.briefAt = parse(briefAt);
    }

    private static LocalTime parse(String value) {
        if (value.isBlank()) {
            return null;
        }
        try {
            LocalTime time = LocalTime.parse(value.trim());
            if (time.isBefore(NOON)) {
                return time;
            }
        } catch (DateTimeException notATime) {
            // Bao cung mot loi ben duoi.
        }
        throw new IllegalStateException(
                "APP_DAILY_BRIEF_AT phai la gio truoc 12:00, dang HH:mm (vi du 07:00), hoac de trong de tat. Nhan: '"
                        + value + "'");
    }

    void sendIfDue(Instant now) {
        if (briefAt == null) {
            return;
        }
        ZoneId zone = owner.zone();
        LocalDateTime local = EventTimes.toLocalDateTime(now, zone);
        LocalDate today = local.toLocalDate();
        LocalTime time = local.toLocalTime();
        if (today.equals(sentOn) || time.isBefore(briefAt) || !time.isBefore(NOON)) {
            return;
        }
        if (handledSince(EventTimes.startOfDay(today, zone), now)) {
            return;
        }
        scanSuggestions(now);
        String text = answers.morning(time.isAfter(briefAt.plus(ON_TIME)));
        SendResult result = sender.send(text);
        if (result.isDelivered()) {
            sentOn = today;
        }

        NotificationLog row = new NotificationLog();
        row.setType(NotificationType.DAILY_BRIEF);
        row.setStatus(result.isDelivered() ? NotificationStatus.SENT : NotificationStatus.FAILED);
        row.setMessage(result.isDelivered() ? text : result.detail());
        row.setSentAt(now);
        logs.save(row);
    }

    /** Quet hong thi chi ghi log: tin buoi sang quan trong hon (P3). */
    private void scanSuggestions(Instant now) {
        try {
            suggestions.scan(now);
        } catch (RuntimeException problem) {
            // Chi ghi ten loai loi: thong diep cua CSDL co the chua ten viec (P12).
            log.error("Khong quet duoc de xuat sang nay: {}", problem.getClass().getSimpleName());
        }
    }

    /** Hom nay da gui duoc, hoac vua gui loi va chua toi luc thu lai. */
    private boolean handledSince(Instant startOfDay, Instant now) {
        return logs.findFirstByTypeAndSentAtGreaterThanEqualOrderBySentAtDescIdDesc(
                        NotificationType.DAILY_BRIEF, startOfDay)
                .map(last -> last.getStatus() == NotificationStatus.SENT
                        || last.getSentAt().plus(RETRY_AFTER).isAfter(now))
                .orElse(false);
    }
}
