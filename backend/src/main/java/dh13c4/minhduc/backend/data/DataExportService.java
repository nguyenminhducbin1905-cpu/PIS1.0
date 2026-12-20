package dh13c4.minhduc.backend.data;

import dh13c4.minhduc.backend.data.DataTables.Table;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Doc toan bo du lieu cho file xuat va trang Du lieu (SRS D1 den D6). Moi bang doc trong MOT transaction chi doc o muc
 * REPEATABLE READ: muc mac dinh READ COMMITTED cho moi cau truy van mot anh chup rieng, giua bang nay va bang kia van lot
 * thay doi. Neu bi goi ben trong mot transaction khac (khi do Spring bo qua muc co lap da khai) thi bao loi thay vi xuat
 * mot ban khong nhat quan.
 */
@Service
public class DataExportService {

    private static final String REPEATABLE_READ = "repeatable read";

    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final AccountTimeZone accountTimeZone;
    private final DataWipeSettings wipeSettings;

    public DataExportService(JdbcTemplate jdbc, Clock clock, AccountTimeZone accountTimeZone,
            DataWipeSettings wipeSettings) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.accountTimeZone = accountTimeZone;
        this.wipeSettings = wipeSettings;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DataExport export() {
        requireSnapshot();
        List<ExportTable> tables = DataTables.ALL.stream().map(this::readTable).toList();
        return new DataExport(DataExport.FORMAT, DataExport.FORMAT_VERSION, clock.instant(),
                accountTimeZone.current().getId(), schemaVersion(), tables);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DataSummaryResponse summary() {
        requireSnapshot();
        List<TableCount> counts = DataTables.ALL.stream()
                .map(table -> new TableCount(table.name(), table.group(), count(table)))
                .toList();
        return new DataSummaryResponse(counts, wipeSettings.enabled(), wipeSettings.instanceName());
    }

    private void requireSnapshot() {
        String level = jdbc.queryForObject("show transaction_isolation", String.class);
        if (!REPEATABLE_READ.equals(level)) {
            throw new IllegalStateException(
                    "Xuat du lieu phai chay trong transaction REPEATABLE READ cua rieng no (SRS D4), dang la: " + level);
        }
    }

    private ExportTable readTable(Table table) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                        "select " + table.selectList() + " from " + qualified(table) + " order by " + table.orderBy())
                .stream()
                .map(ExportValues::row)
                .toList();
        return new ExportTable(table.name(), rows.size(), rows);
    }

    private int count(Table table) {
        Integer count = jdbc.queryForObject("select count(*)::int from " + qualified(table), Integer.class);
        return count == null ? 0 : count;
    }

    /** Phien ban Flyway moi nhat da chay thanh cong (bo qua migration lap lai, khong co version). */
    private String schemaVersion() {
        return jdbc.queryForObject("""
                select version from %s.flyway_schema_history
                where success and version is not null
                order by installed_rank desc
                limit 1
                """.formatted(DataTables.SCHEMA), String.class);
    }

    private static String qualified(Table table) {
        return DataTables.SCHEMA + "." + table.name();
    }
}
