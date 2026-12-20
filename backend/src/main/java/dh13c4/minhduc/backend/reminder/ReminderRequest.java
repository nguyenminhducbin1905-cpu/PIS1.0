package dh13c4.minhduc.backend.reminder;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Tao nhac (SRS R12): ngay va gio dia phuong theo mui gio tai khoan (app_user.timezone), khong phai UTC, khong theo
 * trinh duyet. Gio da qua thi 400. Nut chon nhanh cua giao dien chi la cach dien hai truong nay.
 */
public record ReminderRequest(@NotNull LocalDate date, @NotNull LocalTime time) {
}
