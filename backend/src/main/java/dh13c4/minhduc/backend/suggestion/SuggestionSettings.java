package dh13c4.minhduc.backend.suggestion;

import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Cau hinh de xuat chu dong (SRS P2, P4), doi duoc trong app.env ma khong phai phat hanh lai. Gia tri sai thi app khong
 * khoi dong: chay tiep voi mot che do doan mo thi chu tuong la dang bat.
 */
@Component
class SuggestionSettings {

    private final SuggestionMode mode;
    private final Set<SuggestionKind> kinds;
    private final int busyDayTasks;
    private final int postponedTimes;
    private final int overdueDays;

    SuggestionSettings(
            @Value("${app.suggestion.mode}") String mode,
            @Value("${app.suggestion.kinds}") Set<SuggestionKind> kinds,
            @Value("${app.suggestion.busy-day-tasks}") int busyDayTasks,
            @Value("${app.suggestion.postponed-times}") int postponedTimes,
            @Value("${app.suggestion.overdue-days}") int overdueDays) {
        this.mode = parse(mode);
        this.kinds = Set.copyOf(kinds);
        this.busyDayTasks = atLeastOne("APP_SUGGESTION_BUSY_DAY_TASKS", busyDayTasks);
        this.postponedTimes = atLeastOne("APP_SUGGESTION_POSTPONED_TIMES", postponedTimes);
        this.overdueDays = atLeastOne("APP_SUGGESTION_OVERDUE_DAYS", overdueDays);
    }

    private static SuggestionMode parse(String value) {
        return switch (value.trim()) {
            case "", "off" -> SuggestionMode.OFF;
            case "silent" -> SuggestionMode.SILENT;
            default -> throw new IllegalStateException(
                    "APP_SUGGESTIONS chi nhan off hoac silent (ban nay chua co dot nhan). Nhan: '" + value + "'");
        };
    }

    private static int atLeastOne(String name, int value) {
        if (value < 1) {
            throw new IllegalStateException(name + " phai tu 1 tro len; muon tat mot luat thi bo ten no khoi"
                    + " APP_SUGGESTION_KINDS. Nhan: " + value);
        }
        return value;
    }

    SuggestionMode mode() {
        return mode;
    }

    boolean isOn(SuggestionKind kind) {
        return kinds.contains(kind);
    }

    int busyDayTasks() {
        return busyDayTasks;
    }

    int postponedTimes() {
        return postponedTimes;
    }

    int overdueDays() {
        return overdueDays;
    }
}
