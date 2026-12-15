package dh13c4.minhduc.backend.event;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * Agenda theo ngay (SRS E6). from, to BAO GOM va theo mui gio tai khoan. timezone va today de giao dien khong phai
 * dung dong ho, mui gio cua trinh duyet. days co mot phan tu cho moi ngay tu from den to (ngay trong thi items rong).
 */
public record AgendaResponse(
        @NotNull String timezone,
        @NotNull LocalDate today,
        @NotNull LocalDate from,
        @NotNull LocalDate to,
        @NotNull List<AgendaDayResponse> days) {
}
