package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.goal.GoalResponse;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Trang Hom nay (SRS T1 den T8). today, now theo mui gio tai khoan (now tinh den phut) de giao dien khong dung dong ho
 * trinh duyet. Moi task xuat hien toi da mot lan: trong events, overdue, dueToday, nextDays hoac inProgress.
 * activeGoals la cac Goal ACTIVE kem tien do R9. doneLast7Days dem task la xong tu 00:00 ngay today - 6 den now.
 */
public record TodayResponse(
        @NotNull String timezone,
        @NotNull LocalDate today,
        @NotNull LocalTime now,
        @NotNull List<TodayEventResponse> events,
        @NotNull List<TodayTaskResponse> overdue,
        @NotNull List<TodayTaskResponse> dueToday,
        @NotNull List<TodayDayResponse> nextDays,
        @NotNull List<TodayTaskResponse> inProgress,
        @NotNull List<GoalResponse> activeGoals,
        @NotNull Long doneLast7Days) {
}
