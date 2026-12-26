package dh13c4.minhduc.backend.reminder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Noi dung tin nhac va dong nhat ky (SRS R12), lop thuan, giong quan gia nhu moi tin cua bot (QG1). Tin la chu thuong,
 * khong Markdown (khoi lo ky tu dac biet); moi gio da quy doi sang mui gio tai khoan truoc khi vao day.
 */
final class ReminderMessages {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    private ReminderMessages() {
    }

    /**
     * @param dueLocal han cua task theo mui gio tai khoan, hoac null neu task khong co han
     * @param note loi dan (R13), in nguyen van; null thi khong co dong nay
     */
    static String forTask(String title, LocalDateTime dueLocal, String note, Optional<Duration> late) {
        StringBuilder text = new StringBuilder("Thưa cậu, đừng quên: ").append(title);
        if (dueLocal != null) {
            text.append("\nHạn: ").append(dueLocal.format(DATE_TIME));
        }
        return withLateNote(withNote(text, note), late);
    }

    /** @param startLocal gio bat dau theo mui gio tai khoan (ca ngay thi la 00:00 cua ngay bat dau) */
    static String forEvent(
            String title, LocalDateTime startLocal, boolean allDay, String note, Optional<Duration> late) {
        StringBuilder text = new StringBuilder("Thưa cậu, có lịch: ").append(title).append('\n');
        if (allDay) {
            text.append("Cả ngày ").append(startLocal.toLocalDate().format(DATE));
        } else {
            text.append("Bắt đầu: ").append(startLocal.format(DATE_TIME));
        }
        return withLateNote(withNote(text, note), late);
    }

    /** Noi dung dong nhat ky khi bo qua mot nhac. */
    static String skipped(SkipReason reason) {
        return switch (reason) {
            case LATE -> "Bỏ qua: đã quá cửa sổ gửi bù";
            case TARGET_CLOSED -> "Bỏ qua: việc đã đóng";
        };
    }

    /** "trễ 13 giờ", "trễ 2 giờ 15 phút", "trễ 1 ngày 3 giờ": hai don vi lon nhat khac 0. */
    static String lateText(Duration late) {
        long days = late.toDays();
        long hours = late.toHoursPart();
        long minutes = late.toMinutesPart();
        if (days > 0) {
            return "trễ " + days + " ngày" + (hours > 0 ? " " + hours + " giờ" : "");
        }
        if (hours > 0) {
            return "trễ " + hours + " giờ" + (minutes > 0 ? " " + minutes + " phút" : "");
        }
        return "trễ " + minutes + " phút";
    }

    private static StringBuilder withNote(StringBuilder text, String note) {
        return note == null ? text : text.append("\nDặn: ").append(note);
    }

    private static String withLateNote(StringBuilder text, Optional<Duration> late) {
        late.ifPresent(duration -> text.append("\n(").append(capitalize(lateText(duration))).append(')'));
        return text.toString();
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
