package dh13c4.minhduc.backend.event;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * Mot ngay cua agenda (theo mui gio tai khoan). items: su kien, da sap (ca ngay, keo dai tu hom truoc, roi theo gio).
 * tasks: task co han hieu luc trong ngay (SRS T11), sap theo han; API agenda dien qua AgendaTasks.
 */
public record AgendaDayResponse(
        @NotNull LocalDate date, @NotNull List<AgendaItemResponse> items, @NotNull List<AgendaTaskResponse> tasks) {

    /** Cung ngay va su kien, thay danh sach task. */
    public AgendaDayResponse withTasks(List<AgendaTaskResponse> dueTasks) {
        return new AgendaDayResponse(date, items, dueTasks);
    }
}
