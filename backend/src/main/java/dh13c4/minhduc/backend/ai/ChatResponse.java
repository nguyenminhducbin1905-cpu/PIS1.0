package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Cau tra loi cua trang Tro ly: mot phan, hoac hai phan khi cau hoi co hai y (SRS H1). */
public record ChatResponse(@NotNull List<AnswerResponse> answers) {
}
