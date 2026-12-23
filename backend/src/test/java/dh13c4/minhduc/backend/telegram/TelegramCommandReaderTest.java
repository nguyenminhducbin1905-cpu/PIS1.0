package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Vong doc lenh Telegram (SRS TG2 den TG6) qua Telegram gia tren localhost: ai duoc tra loi, tin nao, va khi loi. */
@ExtendWith(OutputCaptureExtension.class)
class TelegramCommandReaderTest {

    private static final String STRANGER = "111222333";

    private FakeTelegram telegram;

    @BeforeEach
    void startServer() throws IOException {
        telegram = new FakeTelegram(Duration.ofMillis(20));
    }

    @AfterEach
    void stopServer() {
        telegram.close();
    }

    private TelegramCommandReader reader(Supplier<String> ownerChatId, Function<TelegramCommand, String> answers) {
        TelegramApi api = new TelegramApi(telegram.baseUrl(), FakeTelegram.TOKEN);
        return new TelegramCommandReader(api, new TelegramNotificationSender(api, () -> OWNER), ownerChatId, answers);
    }

    private TelegramCommandReader reader() {
        return reader(() -> OWNER, command -> "du lieu " + command);
    }

    @Test
    void theOwnerGetsAnAnswer() {
        telegram.receive(10, OWNER, "/homnay", OWNER, "/tre");

        assertThat(reader().poll()).isZero();

        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu TODAY", OWNER + ": du lieu OVERDUE");
    }

    @Test
    void aStrangerGetsNothingAndIsLoggedWithoutTheText(CapturedOutput output) {
        telegram.receive(10, STRANGER, "/homnay", STRANGER, "mat khau la gi", OWNER, "/tuan");

        reader().poll();

        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu NEXT_DAYS");
        assertThat(output).containsOnlyOnce(STRANGER).doesNotContain("mat khau").doesNotContain(OWNER);
    }

    @Test
    void withoutAnOwnerNobodyIsAnswered() {
        telegram.receive(10, OWNER, "/homnay");

        reader(() -> null, command -> "du lieu").poll();

        assertThat(telegram.sent()).isEmpty();
    }

    @Test
    void anythingElseFromTheOwnerGetsTheHelp() {
        telegram.receive(10, OWNER, "/start", OWNER, "chao PIS", OWNER, "/homnay mai");

        reader().poll();

        assertThat(telegram.sent()).containsExactly(OWNER + ": " + TelegramMessages.help());
    }

    @Test
    void aRepeatedCommandInOneBatchIsAnsweredOnce() {
        telegram.receive(10, OWNER, "/homnay", OWNER, "/tre", OWNER, "/homnay", OWNER, "/HOMNAY");

        reader().poll();

        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu TODAY", OWNER + ": du lieu OVERDUE");
    }

    @Test
    void everyMessageIsReadOnceEvenWhenTelegramRestartsItsNumbers() {
        TelegramCommandReader reader = reader();
        telegram.receive(500, OWNER, "/homnay", OWNER, "/tre");
        reader.poll();
        telegram.receive(42, OWNER, "/tuan");
        reader.poll();
        reader.poll();

        assertThat(telegram.calls("getUpdates")).extracting(params -> params.get("offset"))
                .containsExactly("0", "502", "43");
        assertThat(telegram.calls("getUpdates").getFirst())
                .containsEntry("timeout", "30").containsEntry("allowed_updates", "[\"message\"]");
        assertThat(telegram.sent()).hasSize(3);
    }

    @Test
    void whenTheDatabaseIsDownTheMessagesAreReadAgainLater(CapturedOutput output) {
        boolean[] down = {true};
        TelegramCommandReader reader = reader(
                () -> {
                    if (down[0]) {
                        throw new IllegalStateException("CSDL dang tat");
                    }
                    return OWNER;
                },
                command -> "du lieu " + command);

        telegram.receive(10, OWNER, "/homnay");
        assertThat(reader.poll()).isEqualTo(TelegramCommandReader.FIRST_RETRY);
        down[0] = false;
        telegram.receive(10, OWNER, "/homnay");
        assertThat(reader.poll()).isZero();

        assertThat(telegram.calls("getUpdates")).extracting(params -> params.get("offset")).containsExactly("0", "0");
        assertThat(telegram.sent()).containsExactly(OWNER + ": du lieu TODAY");
        assertThat(output).contains("Da doc lai duoc lenh Telegram");
    }

    @Test
    void anErrorWhileReadingDataIsToldToTheOwnerAndDoesNotStopTheReader() {
        TelegramCommandReader reader = reader(() -> OWNER, command -> {
            if (command == TelegramCommand.TODAY) {
                throw new IllegalStateException("loi thu");
            }
            return "du lieu " + command;
        });
        telegram.receive(10, OWNER, "/homnay", OWNER, "/tre");

        assertThat(reader.poll()).isZero();

        assertThat(telegram.sent())
                .containsExactly(OWNER + ": " + TelegramMessages.FAILED, OWNER + ": du lieu OVERDUE");
    }

    @Test
    void errorsWaitLongerEachTimeAndAreLoggedOnce(CapturedOutput output) {
        TelegramCommandReader reader = reader();
        String conflict = "{\"ok\":false,\"description\":\"Conflict: terminated by other getUpdates\"}";
        for (int i = 0; i < 9; i++) {
            telegram.fail(409, conflict);
        }

        List<Long> waits = IntStream.range(0, 9).mapToObj(i -> reader.poll().toSeconds()).toList();

        assertThat(waits).containsExactly(5L, 10L, 20L, 40L, 80L, 160L, 300L, 300L, 300L);
        assertThat(output).containsOnlyOnce("Telegram 409: Conflict: terminated by other getUpdates");
        assertThat(reader.poll()).isZero();
        telegram.fail(502, "");
        assertThat(reader.poll()).isEqualTo(TelegramCommandReader.FIRST_RETRY);
    }

    @Test
    void telegramCanAskForALongerWait() {
        telegram.fail(429, "{\"ok\":false,\"error_code\":429,\"parameters\":{\"retry_after\":35}}");

        assertThat(reader().poll()).isEqualTo(Duration.ofSeconds(35));
    }

    @Test
    void theMenuIsSetOnceForTheOwnersChatOnly() {
        TelegramCommandReader reader = reader();
        telegram.fail(502, "");
        reader.poll();
        assertThat(telegram.calls("setMyCommands")).isEmpty();
        reader.poll();
        reader.poll();

        assertThat(telegram.calls("setMyCommands")).singleElement().satisfies(params -> {
            assertThat(params).containsEntry("commands", TelegramJson.menu());
            assertThat(params).containsEntry("scope", TelegramJson.chatScope(OWNER));
        });
    }

    @Test
    void aLongAnswerIsSentInSeveralMessages() {
        String line = "• " + "x".repeat(200);
        telegram.receive(10, OWNER, "/tre");

        reader(() -> OWNER, command -> String.join("\n", Collections.nCopies(50, line))).poll();

        assertThat(telegram.sent()).hasSize(3);
    }

    @Test
    void theTokenNeverReachesTheLog(CapturedOutput output) {
        telegram.fail(404, "{\"ok\":false,\"description\":\"no bot " + FakeTelegram.TOKEN + "\"}");
        TelegramCommandReader reader = reader();
        reader.poll();
        telegram.close();
        reader.poll();

        assertThat(output).contains("Telegram 404: no bot ***").contains("Lỗi kết nối tới Telegram")
                .doesNotContain(FakeTelegram.TOKEN).doesNotContain("AAHsecret");
    }
}
