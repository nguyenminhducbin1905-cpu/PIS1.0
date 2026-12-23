package dh13c4.minhduc.backend.user;

import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tai khoan chu duy nhat, doc KHONG can dang nhap: cho cac viec chay nen la bo lap lich nhac viec (SRS R12) va nhan lenh
 * Telegram (SRS TG2). Duong co dang nhap van dung {@link AccountTimeZone}; ca hai doc cung cot app_user.timezone cua cung
 * mot dong (AdminSeeder dam bao chi co mot tai khoan, ten theo .env), nen khong co hai nguon lech nhau.
 */
@Component
public class OwnerAccount {

    private final AppUserRepository users;
    private final String username;

    public OwnerAccount(AppUserRepository users, @Value("${app.auth.admin-username}") String username) {
        this.users = users;
        this.username = username;
    }

    /** Ten dang nhap cua chu, theo .env. */
    public String username() {
        return username;
    }

    @Transactional(readOnly = true)
    public ZoneId zone() {
        return ZoneId.of(find().getTimezone());
    }

    /** chat_id Telegram (app_user.telegram_chat_id), hoac null neu chua dat. */
    @Transactional(readOnly = true)
    public String telegramChatId() {
        return find().getTelegramChatId();
    }

    private AppUser find() {
        return users.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Chua co tai khoan chu '" + username + "'"));
    }
}
