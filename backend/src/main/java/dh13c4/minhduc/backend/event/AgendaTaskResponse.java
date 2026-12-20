package dh13c4.minhduc.backend.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import jakarta.validation.constraints.NotNull;

/**
 * Mot task co han hieu luc trong mot ngay cua Lich (SRS T11), cung dang voi task tren trang Hom nay. eventId co khi
 * task gan mot su kien cung ngay: giao dien hien task trong dong su kien do, khong thanh dong han rieng.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgendaTaskResponse(@NotNull TodayTaskResponse task, Long eventId) {
}
