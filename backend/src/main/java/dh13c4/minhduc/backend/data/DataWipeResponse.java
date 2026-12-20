package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Ket qua Xoa toan bo (SRS D9, D10): so dong da xoa cua tung bang nhom Du lieu theo thu tu {@link DataTables#ALL}, va so
 * giay giao dien cho truoc khi kiem lai so dong (tin dang gui luc xoa co the ghi them mot dong nhat ky).
 */
public record DataWipeResponse(
        @NotNull List<TableCount> deleted,
        @NotNull Integer recheckAfterSeconds) {
}
