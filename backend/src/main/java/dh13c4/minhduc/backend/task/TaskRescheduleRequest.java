package dh13c4.minhduc.backend.task;

import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Doi han cua task (luat R10). dueAt rong nghia la bo han. reason tuy chon, toi da 255 ky tu.
 * Hai lan gui cung mot han thi khong doi gi va khong ghi lich su.
 */
public record TaskRescheduleRequest(Instant dueAt, @Size(max = 255) String reason) {
}
