package dh13c4.minhduc.backend.auth;

import dh13c4.minhduc.backend.user.AppUser;
import dh13c4.minhduc.backend.user.AppUserRepository;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dam bao bang app_user co dung mot tai khoan chu, khop voi .env.
 * Chay moi lan khoi dong va idempotent: chua co thi tao, da co ma .env doi
 * (ten hoac mat khau) thi cap nhat, khong doi thi khong lam gi.
 */
@Slf4j
@Component
public class AdminSeeder implements ApplicationRunner {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public AdminSeeder(
            AppUserRepository users,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.admin-username}") String adminUsername,
            @Value("${app.auth.admin-password}") String adminPassword) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminUsername.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "APP_ADMIN_USERNAME va APP_ADMIN_PASSWORD trong .env khong duoc de trong");
        }

        List<AppUser> existing = users.findAll();
        if (existing.size() > 1) {
            throw new IllegalStateException(
                    "Bang app_user co " + existing.size() + " dong, trong khi he thong chi co mot tai khoan chu");
        }

        if (existing.isEmpty()) {
            AppUser owner = new AppUser();
            owner.setUsername(adminUsername);
            owner.setPasswordHash(passwordEncoder.encode(adminPassword));
            users.save(owner);
            log.info("Da tao tai khoan chu '{}'", adminUsername);
            return;
        }

        AppUser owner = existing.get(0);
        boolean changed = false;
        if (!adminUsername.equals(owner.getUsername())) {
            owner.setUsername(adminUsername);
            changed = true;
        }
        if (!passwordEncoder.matches(adminPassword, owner.getPasswordHash())) {
            owner.setPasswordHash(passwordEncoder.encode(adminPassword));
            changed = true;
        }
        if (changed) {
            users.save(owner);
            log.info("Da cap nhat tai khoan chu '{}' theo .env", adminUsername);
        }
    }
}
