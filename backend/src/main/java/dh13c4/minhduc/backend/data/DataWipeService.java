package dh13c4.minhduc.backend.data;

import dh13c4.minhduc.backend.data.DataTables.Table;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import dh13c4.minhduc.backend.telegram.RecentTalk;
import dh13c4.minhduc.backend.user.AppUser;
import dh13c4.minhduc.backend.user.AppUserRepository;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Xoa toan bo (SRS D8 den D10). Kiem theo thu tu va dung o loi dau: dang tat (truoc ca mat khau, de luc tat day khong
 * thanh cho do mat khau), sai ten moi truong, sai mat khau. Moi lan sai ghi WARN, khong ghi noi dung da go. Xoa moi bang
 * nhom Du lieu trong MOT transaction theo thu tu nguoc khoa ngoai; giu app_user va flyway_schema_history; khong dat lai
 * bo dem id.
 */
@Slf4j
@Service
public class DataWipeService {

    /** Du phong cong them vao thoi gian toi da cua mot lan gui (SRS D10). */
    static final Duration RECHECK_MARGIN = Duration.ofSeconds(5);

    private final DataWipeSettings settings;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final RecentTalk recentTalk;

    public DataWipeService(DataWipeSettings settings, AppUserRepository users, PasswordEncoder passwordEncoder,
            JdbcTemplate jdbc, RecentTalk recentTalk) {
        this.settings = settings;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.recentTalk = recentTalk;
    }

    @Transactional
    public DataWipeResponse wipe(String username, String password, String instanceName) {
        if (!settings.enabled()) {
            throw new DataWipeRejectedException(WipeRejection.WIPE_DISABLED, "Xóa toàn bộ đang tắt trên máy chủ này");
        }
        if (!settings.instanceName().equals(instanceName)) {
            log.warn("Xoa toan bo bi tu choi: sai ten moi truong (SRS D8)");
            throw new DataWipeRejectedException(WipeRejection.CONFIRMATION_MISMATCH, "Tên môi trường không đúng");
        }
        String hash = users.findByUsername(username).map(AppUser::getPasswordHash).orElse(null);
        if (hash == null || password == null || !passwordEncoder.matches(password, hash)) {
            log.warn("Xoa toan bo bi tu choi: sai mat khau (SRS D8)");
            throw new DataWipeRejectedException(WipeRejection.PASSWORD_MISMATCH, "Mật khẩu không đúng");
        }

        List<Table> tables = DataTables.dataTables();
        Map<String, Integer> removed = new HashMap<>();
        for (Table table : tables.reversed()) {
            removed.put(table.name(), jdbc.update("delete from " + table.qualifiedName()));
        }
        recentTalk.clear();
        List<TableCount> deleted = tables.stream()
                .map(table -> new TableCount(table.name(), table.group(), removed.get(table.name())))
                .toList();
        log.info("Xoa toan bo tren moi truong '{}': {}", settings.instanceName(), deleted.stream()
                .map(count -> count.name() + "=" + count.count())
                .collect(Collectors.joining(", ")));
        return new DataWipeResponse(deleted, recheckAfterSeconds());
    }

    /** Thoi gian toi da cua mot lan gui Telegram cong du phong: hien 5 + 10 + 5 = 20 giay (SRS D10). */
    static int recheckAfterSeconds() {
        return (int) TelegramNotificationSender.maxAttemptDuration().plus(RECHECK_MARGIN).toSeconds();
    }
}
