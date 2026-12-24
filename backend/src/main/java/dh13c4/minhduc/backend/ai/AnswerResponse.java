package dh13c4.minhduc.backend.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * Mot phan cua cau tra loi, ung voi mot loi goi trong phieu (SRS H4). understood la phan sau "Tôi hiểu: "; from, to va
 * Project la nhung gi da that su xem, de giao dien dan toi dung trang. Lenh va cau xa giao (QG5) khong qua AI nen chi
 * co text. Trong text, dong bat dau bang "• " la mot muc cua danh sach, dong thut vao thuoc muc ngay tren.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnswerResponse(
        String understood,
        AiFunction fn,
        LocalDate from,
        LocalDate to,
        Long projectId,
        String projectName,
        @NotNull String text) {

    static AnswerResponse withoutAi(String text) {
        return new AnswerResponse(null, null, null, null, null, null, text);
    }
}
