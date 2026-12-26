package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

/**
 * Dong y gui mot ban xem truoc (SRS H9). Chi bo bot duoc, khong them duoc: moi chu trong context gui di deu do
 * {@link ClaudeContext} dung.
 *
 * @param removedLines so thu tu (tu 0) cac dong cua context ma chu bo
 */
public record ClaudeSendRequest(@NotNull Set<Integer> removedLines) {
}
