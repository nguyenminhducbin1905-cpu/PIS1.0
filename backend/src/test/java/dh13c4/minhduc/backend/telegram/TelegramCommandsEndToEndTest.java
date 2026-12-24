package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.IOException;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Ca app o che do telegram voi Telegram gia (SRS TG2, TG4): chi can cau hinh nhu ban that la bot tu doc lenh, tra loi
 * chu va im lang voi nguoi la. DirtiesContext de tat luong doc lenh ngay sau test.
 */
@SpringBootTest(properties = {
    "app.notify.sender=telegram",
    "app.telegram.bot-token=" + FakeTelegram.TOKEN,
    "app.telegram.chat-id=" + FakeTelegram.OWNER
})
@DirtiesContext
class TelegramCommandsEndToEndTest {

    private static FakeTelegram telegram;

    @DynamicPropertySource
    static void useTheFakeTelegram(DynamicPropertyRegistry registry) throws IOException {
        telegram = new FakeTelegram(Duration.ofMillis(200));
        registry.add("app.telegram.api-base-url", telegram::baseUrl);
    }

    @AfterAll
    static void stopServer() {
        telegram.close();
    }

    @Test
    void theRunningAppAnswersItsOwnerOnly() {
        telegram.receive(1, "111222333", "/homnay", OWNER, "/tre", "111222333", "chào", OWNER, "cảm ơn nhé");

        await().atMost(Duration.ofSeconds(20)).until(() -> telegram.calls("getUpdates").size() > 2);

        assertThat(telegram.sent()).hasSize(2)
                .allSatisfy(message -> assertThat(message).startsWith(OWNER + ": [test] ")); // ten moi truong, SRS D7
        assertThat(telegram.sent().getFirst()).startsWith(OWNER + ": [test] Quá hạn: ");
        assertThat(telegram.sent().getLast()).containsPattern("thưa cậu|cậu chủ");
        assertThat(telegram.calls("setMyCommands")).hasSize(1);
    }
}
