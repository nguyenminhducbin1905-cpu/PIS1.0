package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Mot bang trong file xuat (SRS D2). count luon bang so phan tu cua rows: hai so lech nhau nghia la file bi cat do.
 * Moi dong giu nguyen dang bang CSDL: ten truong la ten cot.
 */
public record ExportTable(
        @NotNull String name,
        @NotNull Integer count,
        @NotNull List<Map<String, Object>> rows) {
}
