package dh13c4.minhduc.backend.user;

import java.time.ZoneId;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mui gio cua tai khoan dang dang nhap (lay tu app_user.timezone theo ten trong JWT). Moi phep quy doi ngay gio
 * dia phuong cua lich dung mui gio nay, khong dung mui gio cua trinh duyet hay cua may chu (SRS E2).
 */
@Service
public class AccountTimeZone {

    private final AppUserRepository users;

    public AccountTimeZone(AppUserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public ZoneId current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new IllegalStateException("Chua dang nhap nen khong xac dinh duoc mui gio tai khoan");
        }
        AppUser user = users.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException(
                        "Khong tim thay tai khoan " + authentication.getName()));
        return ZoneId.of(user.getTimezone());
    }
}
