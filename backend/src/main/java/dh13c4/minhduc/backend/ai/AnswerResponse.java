package dh13c4.minhduc.backend.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

/**
 * Mot phan cua cau tra loi, ung voi mot loi goi trong phieu (SRS H4). understood la phan sau "Tôi hiểu: "; from, to va
 * Project la nhung gi da that su xem, de giao dien dan toi dung trang. Lenh va cau xa giao (QG5) khong qua AI nen chi
 * co text. Trong text, dong bat dau bang "• " la mot muc cua danh sach, dong thut vao thuoc muc ngay tren.
 *
 * @param sources cac doan 4B da dua vao, chi co voi ham SEARCH
 * @param memoryDraft dieu chu vua nho ghi lai (SRS H12): giao dien cho sua roi moi luu
 * @param choices cac nut cua ban nhap thay doi (SRS TG9); chua bam Luu thi chua ghi gi
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnswerResponse(
        String understood,
        AiFunction fn,
        LocalDate from,
        LocalDate to,
        Long projectId,
        String projectName,
        @NotNull String text,
        List<SourceResponse> sources,
        String memoryDraft,
        List<ChangeChoice> choices) {

    /** Cau tra loi khong kem nut nao. */
    AnswerResponse(
            String understood,
            AiFunction fn,
            LocalDate from,
            LocalDate to,
            Long projectId,
            String projectName,
            String text,
            List<SourceResponse> sources,
            String memoryDraft) {
        this(understood, fn, from, to, projectId, projectName, text, sources, memoryDraft, null);
    }

    static AnswerResponse withoutAi(String text) {
        return of(null, null, text);
    }

    static AnswerResponse memoryDraft(String content) {
        return new AnswerResponse(null, null, null, null, null, null,
                "Tôi ghi lại như sau. Cậu xem đúng chưa rồi bấm Lưu.", null, content);
    }

    /** Phan khong gan voi khoang ngay hay Project nao. */
    static AnswerResponse of(AiFunction fn, String understood, String text) {
        return new AnswerResponse(understood, fn, null, null, null, null, text, null, null);
    }

    static AnswerResponse change(String text, List<ChangeChoice> choices) {
        return new AnswerResponse(null, null, null, null, null, null, text, null, null, choices);
    }
}
