package dh13c4.minhduc.backend.event;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/** Cac su kien cua mot ngay (theo mui gio tai khoan), da sap: ca ngay, keo dai tu hom truoc, roi theo gio. */
public record AgendaDayResponse(@NotNull LocalDate date, @NotNull List<AgendaItemResponse> items) {
}
