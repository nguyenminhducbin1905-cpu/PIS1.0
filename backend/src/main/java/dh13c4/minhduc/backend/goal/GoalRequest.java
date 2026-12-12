package dh13c4.minhduc.backend.goal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Du lieu tao/sua Goal. Trang thai khong sua o day: dung cac hanh dong complete, archive, restore, reopen. */
public record GoalRequest(
        @NotBlank @Size(max = 150) String name,
        String description,
        LocalDate startDate,
        LocalDate dueDate) {
}
