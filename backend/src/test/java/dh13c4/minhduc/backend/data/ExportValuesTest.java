package dh13c4.minhduc.backend.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Cach ghi gia tri vao file xuat (SRS D2). */
class ExportValuesTest {

    @Test
    void timestampsBecomeIsoUtcWithZ() {
        Instant instant = Instant.parse("2032-07-14T03:00:00Z");
        assertThat(ExportValues.value("due_at", Timestamp.from(instant))).isEqualTo("2032-07-14T03:00:00Z");
        assertThat(ExportValues.value("due_at", OffsetDateTime.of(2032, 7, 14, 10, 0, 0, 0, ZoneOffset.ofHours(7))))
                .isEqualTo("2032-07-14T03:00:00Z");
        assertThat(ExportValues.value("created_at", Timestamp.from(Instant.parse("2032-07-14T03:00:00.123456Z"))))
                .isEqualTo("2032-07-14T03:00:00.123456Z");
    }

    @Test
    void datesBecomeIsoDates() {
        assertThat(ExportValues.value("due_date", Date.valueOf(LocalDate.of(2032, 8, 1)))).isEqualTo("2032-08-01");
    }

    @Test
    void textNumbersFlagsAndNullStayAsTheyAre() {
        assertThat(ExportValues.value("title", "Học bài")).isEqualTo("Học bài");
        assertThat(ExportValues.value("is_all_day", true)).isEqualTo(true);
        assertThat(ExportValues.value("priority", (short) 2)).isEqualTo((short) 2);
        assertThat(ExportValues.value("progress", 40)).isEqualTo(40);
        assertThat(ExportValues.value("task_id", 7L)).isEqualTo(7L);
        assertThat(ExportValues.value("amount", new BigDecimal("1.50"))).isEqualTo(new BigDecimal("1.50"));
        assertThat(ExportValues.value("description", null)).isNull();
    }

    @Test
    void anUnknownTypeIsRefusedInsteadOfGuessed() {
        assertThatThrownBy(() -> ExportValues.value("embedding", new float[] {1f}))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("embedding");
    }

    @Test
    void aRowKeepsColumnOrderAndNullColumns() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("task_id", 3L);
        raw.put("description", null);
        raw.put("due_at", Timestamp.from(Instant.parse("2032-07-14T03:00:00Z")));

        Map<String, Object> row = ExportValues.row(raw);

        assertThat(List.copyOf(row.keySet())).containsExactly("task_id", "description", "due_at");
        assertThat(row).containsEntry("description", null).containsEntry("due_at", "2032-07-14T03:00:00Z");
    }
}
