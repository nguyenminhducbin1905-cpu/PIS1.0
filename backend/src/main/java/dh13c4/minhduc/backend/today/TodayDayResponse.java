package dh13c4.minhduc.backend.today;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/** Mot ngay cua muc "7 ngay toi" (SRS T5): ngay theo mui gio tai khoan, chi ngay co task. */
public record TodayDayResponse(@NotNull LocalDate date, @NotNull List<TodayTaskResponse> tasks) {
}
