package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Trang Du lieu (SRS D6): so dong tung bang theo thu tu {@link DataTables#ALL}, Xoa toan bo dang bat hay tat, va ten
 * moi truong khi dang bat (tat thi null).
 */
public record DataSummaryResponse(
        @NotNull List<TableCount> tables,
        @NotNull Boolean wipeEnabled,
        String instanceName) {
}
