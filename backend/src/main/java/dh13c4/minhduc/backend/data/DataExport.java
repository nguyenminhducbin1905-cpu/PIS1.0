package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * File xuat toan bo du lieu (SRS D2). formatVersion chi tang khi doi cau truc file; them cot hay bang qua migration thi
 * khong tang (schemaVersion da ghi lai). tables theo thu tu khoa ngoai cua {@link DataTables#ALL}.
 */
public record DataExport(
        @NotNull String format,
        @NotNull Integer formatVersion,
        @NotNull Instant exportedAt,
        @NotNull String timezone,
        @NotNull String schemaVersion,
        @NotNull List<ExportTable> tables) {

    public static final String FORMAT = "pis-export";
    public static final int FORMAT_VERSION = 1;

    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    /** pis-export-YYYYMMDD-HHmm.json theo gio tai khoan. */
    public String fileName() {
        LocalDateTime local = LocalDateTime.ofInstant(exportedAt, ZoneId.of(timezone));
        return "pis-export-" + FILE_STAMP.format(local) + ".json";
    }
}
