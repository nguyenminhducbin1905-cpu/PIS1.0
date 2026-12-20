package dh13c4.minhduc.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/**
 * chat_id Telegram dong bo tu .env vao app_user.telegram_chat_id moi lan khoi dong, nhu ten dang nhap (SRS R12): .env
 * la nguon, de trong thi cot ve NULL. Chay lai seeder voi gia tri khac trong transaction cua test (tu rollback).
 */
@SpringBootTest
@Transactional
class AdminSeederTelegramChatIdTest {

    @Autowired
    private AppUserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    @Test
    void theChatIdFollowsTheEnvFile() {
        seed(" 987654 ");
        assertThat(chatId()).isEqualTo("987654");

        seed("");
        assertThat(chatId()).isNull();
    }

    private void seed(String chatId) {
        new AdminSeeder(users, passwordEncoder, adminUsername, adminPassword, chatId)
                .run(new DefaultApplicationArguments());
        users.flush();
    }

    private String chatId() {
        return users.findByUsername(adminUsername).orElseThrow().getTelegramChatId();
    }
}
