package dh13c4.minhduc.backend.data;

import java.util.List;

/**
 * Danh sach bang DUY NHAT cho xuat, tom tat va Xoa toan bo (SRS D1, D3). Moi bang that cua schema core va ai phai nam
 * dung mot nhom: Du lieu, Tai khoan (ALL) hoac He thong (SYSTEM); DataTablesCatalogTest so voi information_schema nen
 * them bang ma quen xep nhom thi test do. ALL theo THU TU KHOA NGOAI (bang duoc tro toi dung truoc), test cung kiem.
 * Ten bang va cot chi la hang so trong file nay, khong bao gio lay tu dau vao, nen ghep thang vao SQL duoc.
 */
public final class DataTables {

    public static final String SCHEMA = "core";

    public enum Group {
        /** Xuat, khong xoa. */
        ACCOUNT,
        /** Xuat va bi Xoa toan bo. */
        DATA
    }

    /**
     * @param orderBy khoa chinh, de dong trong file xep theo khoa chinh tang dan
     * @param exportedColumns cot duoc xuat; rong la moi cot (bang nhom Du lieu)
     * @param excludedColumns cot KHONG xuat; moi cot cua bang co danh sach cot phai nam dung mot trong hai danh sach
     */
    public record Table(String name, Group group, String orderBy, List<String> exportedColumns,
            List<String> excludedColumns) {

        static Table data(String name, String orderBy) {
            return new Table(name, Group.DATA, orderBy, List.of(), List.of());
        }

        /** Phan sau SELECT: danh sach cot cho phep, hoac moi cot. */
        String selectList() {
            return exportedColumns.isEmpty() ? "*" : String.join(", ", exportedColumns);
        }
    }

    public static final List<Table> ALL = List.of(
            new Table("app_user", Group.ACCOUNT, "user_id",
                    List.of("user_id", "username", "display_name", "timezone", "created_at"),
                    List.of("password_hash", "telegram_chat_id")),
            Table.data("goal", "goal_id"),
            Table.data("project", "project_id"),
            Table.data("task", "task_id"),
            Table.data("tag", "tag_id"),
            Table.data("task_tag", "task_id, tag_id"),
            Table.data("calendar_event", "event_id"),
            Table.data("reminder", "reminder_id"),
            Table.data("notification_log", "notification_id"),
            Table.data("task_reschedule_history", "reschedule_id"));

    /** Bang he thong cua schema core: khong xuat, khong xoa. */
    public static final List<String> SYSTEM = List.of("flyway_schema_history");

    private DataTables() {
    }

    /** Cac bang nhom Du lieu, theo thu tu khoa ngoai. */
    public static List<Table> dataTables() {
        return ALL.stream().filter(table -> table.group() == Group.DATA).toList();
    }
}
