package dh13c4.minhduc.backend.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

/**
 * Mot su kien tren mot ngay cua agenda. startTime vang mat: ca ngay hoac bat dau tu ngay truoc. endTime vang mat:
 * ca ngay, keo sang ngay sau, hoac ket thuc dung 00:00 ngay sau (hien thi la het ngay).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgendaItemResponse(
        @NotNull EventResponse event,
        LocalTime startTime,
        LocalTime endTime,
        @NotNull Boolean continuesFromPreviousDay,
        @NotNull Boolean continuesToNextDay) {
}
