package dh13c4.minhduc.backend.data;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.data.DataTables.Group;
import dh13c4.minhduc.backend.data.DataTables.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Danh sach bang dung chung (SRS D1, D3) so voi CSDL that (pis_test). Them bang, them cot vao app_user hay doi ten cot
 * ma quen sua {@link DataTables} thi test do, thay vi file xuat thieu bang, xoa sot bang hay lo cot bi mat.
 */
@SpringBootTest
class DataTablesCatalogTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void everyRealTableIsClassifiedExactlyOnce() {
        List<String> classified = new ArrayList<>();
        DataTables.ALL.forEach(table -> classified.add(DataTables.SCHEMA + "." + table.name()));
        DataTables.SYSTEM.forEach(name -> classified.add(DataTables.SCHEMA + "." + name));

        List<String> actual = jdbc.queryForList("""
                select table_schema || '.' || table_name from information_schema.tables
                where table_schema in ('core', 'ai') and table_type = 'BASE TABLE'
                """, String.class);

        assertThat(classified).doesNotHaveDuplicates();
        assertThat(classified).containsExactlyInAnyOrderElementsOf(actual);
    }

    @Test
    void onlyTheAccountTableIsKeptAndItListsEveryColumn() {
        assertThat(DataTables.ALL).filteredOn(table -> table.group() == Group.ACCOUNT)
                .extracting(Table::name).containsExactly("app_user");
        assertThat(DataTables.dataTables()).hasSize(9);
        // Bang nhom Du lieu xuat moi cot (SRS D3).
        assertThat(DataTables.dataTables()).allSatisfy(table -> {
            assertThat(table.exportedColumns()).isEmpty();
            assertThat(table.excludedColumns()).isEmpty();
        });
    }

    @Test
    void everyAccountColumnIsEitherExportedOrExcluded() {
        Table account = DataTables.ALL.getFirst();
        List<String> listed = new ArrayList<>(account.exportedColumns());
        listed.addAll(account.excludedColumns());

        List<String> actual = jdbc.queryForList("""
                select column_name from information_schema.columns
                where table_schema = ? and table_name = ?
                """, String.class, DataTables.SCHEMA, account.name());

        assertThat(listed).doesNotHaveDuplicates();
        assertThat(listed).containsExactlyInAnyOrderElementsOf(actual);
    }

    @Test
    void tablesComeInForeignKeyOrder() {
        List<String> order = DataTables.ALL.stream().map(Table::name).toList();
        List<Map<String, Object>> foreignKeys = jdbc.queryForList("""
                select c.conname, child.relname as child, parent.relname as parent
                from pg_constraint c
                join pg_class child on child.oid = c.conrelid
                join pg_class parent on parent.oid = c.confrelid
                join pg_namespace n on n.oid = c.connamespace
                where n.nspname = ? and c.contype = 'f'
                """, DataTables.SCHEMA);

        assertThat(foreignKeys).as("chong test rong").isNotEmpty();
        assertThat(foreignKeys)
                .filteredOn(fk -> !fk.get("child").equals(fk.get("parent")))
                .allSatisfy(fk -> assertThat(order.indexOf((String) fk.get("child")))
                        .as("%s: bang %s phai dung sau bang %s", fk.get("conname"), fk.get("child"), fk.get("parent"))
                        .isGreaterThan(order.indexOf((String) fk.get("parent"))));
    }
}
