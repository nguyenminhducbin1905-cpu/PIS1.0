package dh13c4.minhduc.backend.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Du lieu tao/sua su kien (PUT thay toan bo). Ngay gio la gio DIA PHUONG theo mui gio tai khoan, khong phai UTC
 * (SRS E2): endDate BAO GOM; ca ngay thi khong gui startTime, endTime; co gio thi bat buoc ca hai.
 * Co taskId ma projectId trong thi may chu tu dien Project cua task; khac nhau thi 400 (SRS E4).
 */
public record EventRequest(
        @NotBlank @Size(max = 255) String title,
        String description,
        @Size(max = 255) String location,
        @Size(max = 500) String reminderNote,
        Long projectId,
        Long taskId,
        @NotNull Boolean allDay,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        LocalTime startTime,
        LocalTime endTime) {
}
