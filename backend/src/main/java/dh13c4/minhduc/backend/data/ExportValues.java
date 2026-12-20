package dh13c4.minhduc.backend.data;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Doi gia tri doc tu JDBC sang gia tri ghi vao file xuat (SRS D2): timestamptz thanh chuoi ISO-8601 UTC co Z, date
 * thanh YYYY-MM-DD, so, chu, dung/sai giu nguyen, NULL thanh null. Kieu khac (mang, jsonb, vector...) thi BAO LOI thay
 * vi doan cach ghi: cot kieu moi phai duoc quyet cach bieu dien (va co the tang formatVersion) truoc khi vao file.
 */
final class ExportValues {

    private ExportValues() {
    }

    /** Mot dong, giu thu tu cot cua cau truy van. */
    static Map<String, Object> row(Map<String, Object> raw) {
        Map<String, Object> row = new LinkedHashMap<>();
        raw.forEach((column, value) -> row.put(column, value(column, value)));
        return row;
    }

    static Object value(String column, Object value) {
        return switch (value) {
            case null -> null;
            case Timestamp timestamp -> timestamp.toInstant().toString();
            case OffsetDateTime dateTime -> dateTime.toInstant().toString();
            case Date date -> date.toLocalDate().toString();
            case String text -> text;
            case Boolean flag -> flag;
            case Short number -> number;
            case Integer number -> number;
            case Long number -> number;
            case BigDecimal number -> number;
            default -> throw new IllegalStateException(
                    "Cot " + column + " co kieu chua co cach ghi vao file xuat: " + value.getClass().getName());
        };
    }
}
