package dh13c4.minhduc.backend.user;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Hom nay va gio hien tai theo mui gio tai khoan (app_user.timezone), de giao dien khong phai dung dong ho hay mui
 * gio cua trinh duyet (SRS E2, R12: tat nut chon nhanh nhac viec da qua gio). now tinh den phut.
 */
public record AccountClockResponse(@NotNull String timezone, @NotNull LocalDate today, @NotNull LocalTime now) {
}
