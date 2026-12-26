package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.FakeTelegram.CLAUDE_TOKEN;
import static dh13c4.minhduc.backend.telegram.FakeTelegram.GROUP;
import static dh13c4.minhduc.backend.telegram.FakeTelegram.OWNER;
import static dh13c4.minhduc.backend.telegram.FakeTelegram.TOKEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Nhom co bot Claude (SRS TG8): cau hinh phai dung, bot nao noi cau nao, va Telegram tu choi thi lam gi. */
@ExtendWith(OutputCaptureExtension.class)
class TelegramGroupTest {

    private static final String REFUSED = "{\"ok\":false,\"description\":\"Bad Request: khong hieu\"}";
    private static final FoldedText TEXT =
            new FoldedText(List.of("Xem trước"), "Bản gửi", "- [ ] Viết Chương 3", List.of("Tốn 0,1 USD"));
    private static final List<List<Button>> BUTTONS = List.of(List.of(new Button("Gửi", "send:4", true)));
    private static final Press PRESS = new Press("bam-1", "ask:", 56, 55L, "mai có gì");

    private FakeTelegram telegram;

    @BeforeEach
    void startServer() throws IOException {
        telegram = new FakeTelegram(Duration.ofMillis(20));
    }

    @AfterEach
    void stopServer() {
        telegram.close();
    }

    private TelegramGroup group(String groupId, String claudeToken, String ownerId, String instance) {
        InstanceName name = new InstanceName(instance);
        NotificationSender sender =
                new TelegramNotificationSender(new TelegramApi(telegram.baseUrl(), TOKEN), () -> OWNER, name);
        return new TelegramGroup(sender, name, groupId, claudeToken, TOKEN, ownerId, telegram.baseUrl());
    }

    private TelegramGroup group() {
        return group(GROUP, CLAUDE_TOKEN, OWNER, "server");
    }

    private static String rich(Map<String, String> message, String kind) {
        return JsonPath.read(message.get("rich_message"), "$." + kind);
    }

    // ---- Cau hinh ----

    @Test
    void withoutTheTwoSettingsThereIsNoGroup() {
        assertThat(group("", " ", "", "server").exists()).isFalse();
        assertThat(group().exists()).isTrue();
        assertThat(group(" " + GROUP + " ", " " + CLAUDE_TOKEN + " ", " " + OWNER, "server").id())
                .as("khoang trang thua khi dan").isEqualTo(GROUP);
    }

    @Test
    void inLogModeNothingIsSentSoThereIsNoGroup() {
        TelegramGroup group = new TelegramGroup(text -> SendResult.delivered(), new InstanceName("server"),
                GROUP, CLAUDE_TOKEN, "", "", telegram.baseUrl());

        assertThat(group.exists()).isFalse();
    }

    @ParameterizedTest(name = "{3}")
    @CsvSource({
        "-1001234567890, '', 987654, phai co cung nhau",
        "'', 555:abc, 987654, phai co cung nhau",
        "1234567890, 555:abc, 987654, bat dau bang dau tru",
        "@nhom, 555:abc, 987654, bat dau bang dau tru",
        "-1001234567890, 555:abc, '', phai la so tai khoan cua chu",
        "-1001234567890, 555:abc, -100222, phai la so tai khoan cua chu",
        "-1001234567890, khong-phai-token, 987654, sai dinh dang",
        "-1001234567890, 123456789:AAHsecretTOKEN_value-xyz, 987654, phai la mot bot khac bot PIS",
    })
    void aWrongSettingStopsTheAppAndNeverPrintsTheToken(String groupId, String claudeToken, String owner, String why) {
        assertThatThrownBy(() -> group(groupId, claudeToken, owner, "server"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(why).hasMessageContaining("README")
                .message().doesNotContain("AAHsecret").doesNotContain("555:abc").doesNotContain("khong-phai-token");
    }

    // ---- Bot PIS ----

    @Test
    void pisShowsATextWithAFoldedPartUnderTheQuestion() {
        assertThat(group(GROUP, CLAUDE_TOKEN, OWNER, "dev").show(55, TEXT, BUTTONS).isDelivered()).isTrue();

        assertThat(telegram.calls("sendRichMessage")).singleElement().satisfies(message -> {
            assertThat(message).containsEntry("chat_id", GROUP)
                    .containsEntry("reply_parameters", TelegramJson.replyTo(55))
                    .containsEntry("reply_markup", TelegramJson.keyboard(BUTTONS));
            assertThat(rich(message, "html")).isEqualTo(TEXT.html("[dev] "));
        });
        assertThat(telegram.calls("sendMessage")).isEmpty();
        assertThat(telegram.all()).noneMatch(FakeTelegram.Call::byClaude);
    }

    @Test
    void aLongAnswerIsCutAndOnlyTheLastPartHasTheButtons() {
        String text = ("x".repeat(80) + "\n").repeat(60).strip();

        assertThat(group().say(55, text, BUTTONS).isDelivered()).isTrue();

        List<Map<String, String>> parts = telegram.calls("sendMessage");
        assertThat(parts).hasSize(2).allSatisfy(part ->
                assertThat(part).containsEntry("reply_parameters", TelegramJson.replyTo(55)));
        assertThat(parts.getFirst()).doesNotContainKey("reply_markup");
        assertThat(parts.getLast()).containsEntry("reply_markup", TelegramJson.keyboard(BUTTONS));
    }

    @Test
    void ifTelegramRefusesTheLayoutTheSameWordsGoOutPlain() {
        telegram.answerWith(false, "sendRichMessage", 400, REFUSED);

        assertThat(group().show(55, TEXT, BUTTONS).isDelivered()).isTrue();

        assertThat(telegram.calls("sendMessage")).containsExactly(Map.of(
                "chat_id", GROUP,
                "text", TEXT.plain(),
                "reply_parameters", TelegramJson.replyTo(55),
                "reply_markup", TelegramJson.keyboard(BUTTONS)));
    }

    /** Loi mang thi khong dang lai kieu khac: co the ban dau da toi noi. */
    @Test
    void aNetworkErrorIsNotAReasonToPostTwice() {
        telegram.answerWith(false, "sendRichMessage", 502, "");

        assertThat(group().show(55, TEXT, BUTTONS).isDelivered()).isFalse();

        assertThat(telegram.calls("sendMessage")).isEmpty();
    }

    @Test
    void pisChangesItsOwnMessageAndCanRemoveTheButtons() {
        assertThat(group().change(PRESS, TEXT, List.of()).isDelivered()).isTrue();

        assertThat(telegram.calls("editMessageText")).singleElement().satisfies(message -> {
            assertThat(message).containsEntry("chat_id", GROUP).containsEntry("message_id", "56")
                    .containsEntry("reply_markup", TelegramJson.keyboard(List.of()));
            assertThat(rich(message, "html")).isEqualTo(TEXT.html(""));
        });
        assertThat(telegram.calls("sendRichMessage")).isEmpty();
    }

    @Test
    void aMessageThatCannotBeChangedIsPostedAgain() {
        telegram.answerWith(false, "editMessageText", 400, REFUSED);

        assertThat(group().change(PRESS, TEXT, BUTTONS).isDelivered()).isTrue();

        assertThat(telegram.calls("sendRichMessage")).singleElement().satisfies(message ->
                assertThat(message).containsEntry("reply_parameters", TelegramJson.replyTo(55)));
    }

    // ---- Bot Claude ----

    @Test
    void theClaudeBotAnswersUnderTheQuestionAsItself() {
        TelegramGroup dev = group(GROUP, CLAUDE_TOKEN, OWNER, "dev");

        assertThat(dev.claudeSays(55, "**Làm** việc A trước. ![x](https://x.vn/a.png)").isDelivered()).isTrue();

        assertThat(telegram.calls(true, "sendRichMessage")).singleElement().satisfies(message -> {
            assertThat(message).containsEntry("chat_id", GROUP)
                    .containsEntry("reply_parameters", TelegramJson.replyTo(55));
            assertThat(rich(message, "markdown"))
                    .isEqualTo("[dev]\n\n**Làm** việc A trước. \\![x](https://x.vn/a.png)");
        });
        assertThat(telegram.all()).allMatch(FakeTelegram.Call::byClaude);
    }

    /** Nhom thuong danh so tin rieng cho tung bot: so cua PIS dua cho bot Claude se tro nham tin. */
    @Test
    void inABasicGroupTheClaudeBotDoesNotReplyToANumberOfPis() {
        group("-4012345678", CLAUDE_TOKEN, OWNER, "server").claudeSays(55, "Làm việc A trước.");

        assertThat(telegram.calls(true, "sendRichMessage")).singleElement()
                .satisfies(message -> assertThat(message).doesNotContainKey("reply_parameters"));
    }

    @Test
    void anAnswerTelegramCannotLayOutIsPostedPlainAndWhole() {
        telegram.answerWith(true, "sendRichMessage", 400, REFUSED);
        String answer = ("| Việc | Hạn |\n" + "x".repeat(80) + "\n").repeat(60).strip();

        assertThat(group().claudeSays(55, answer).isDelivered()).isTrue();

        List<Map<String, String>> parts = telegram.calls(true, "sendMessage");
        assertThat(parts).hasSizeGreaterThan(1).allSatisfy(part ->
                assertThat(part).containsEntry("chat_id", GROUP)
                        .containsEntry("reply_parameters", TelegramJson.replyTo(55)));
        assertThat(String.join("\n", parts.stream().map(part -> part.get("text")).toList())).isEqualTo(answer);
    }

    @Test
    void onlyTheClaudeBotShowsThatItIsTyping() {
        assertThat(group().claudeTyping().isDelivered()).isTrue();
        telegram.answerWith(true, "sendChatAction", 400, REFUSED);
        assertThat(group().claudeTyping().isDelivered()).as("chua duoc them vao nhom").isFalse();

        assertThat(telegram.calls("sendChatAction")).isEmpty();
    }

    /** Cung luat voi trang web: HTML va anh AI viet ra khong duoc chay hay tu tai tu ben ngoai. */
    @Test
    void picturesAndHtmlInTheAnswerStayWords() {
        assertThat(TelegramGroup.harmless(
                "![a](https://x.vn/a.png) <img src=x> </b> <!-- a --> \\<i> 3 < 5 [b](https://b.vn)"))
                .isEqualTo("\\![a](https://x.vn/a.png) \\<img src=x> \\</b> \\<!-- a --> \\<i> 3 < 5 [b](https://b.vn)");
    }

    /** Telegram hien doan ma nguyen van: danh dau trong do thi chu se thay "\\<String>". */
    @Test
    void codeInTheAnswerIsLeftAlone() {
        String code = """
                Dùng `List<String>`:

                1. Khai báo:
                   ```java
                   Map<String, List<Integer>> a; // ![x]
                   ```
                """;

        assertThat(TelegramGroup.harmless(code + "Rồi <b>`x`")).isEqualTo(code + "Rồi \\<b>`x`");
        assertThat(TelegramGroup.harmless("``a`<b>`` <b>")).isEqualTo("``a`<b>`` \\<b>");
        assertThat(TelegramGroup.harmless("```\n<chưa đóng>")).isEqualTo("```\n<chưa đóng>");
        assertThat(TelegramGroup.harmless("giá ``` <b> và \\`<i>`")).as("khong phai doan ma")
                .isEqualTo("giá ``` \\<b> và \\`\\<i>`");
    }

    // ---- Kiem luc khoi dong ----

    @Test
    void whatIsMissingInTheGroupIsLoggedWithoutAToken(CapturedOutput output) {
        telegram.answerWith(false, "getMe", 200, "{\"ok\":true,\"result\":{\"can_read_all_group_messages\":false}}");
        telegram.answerWith(true, "getChat", 400,
                "{\"ok\":false,\"description\":\"chat not found " + CLAUDE_TOKEN + "\"}");

        group().check();

        assertThat(output).contains("Bot PIS chi thay lenh trong nhom").contains("Group Privacy")
                .contains("Bot Claude chua nhan duoc vao nhom").contains("chat not found ***")
                .doesNotContain("BBclaude");
    }

    @Test
    void whenBothBotsAreReadyNothingIsWarned(CapturedOutput output) {
        group().check();

        assertThat(output).contains("bot Claude da o trong nhom").doesNotContain("WARN");
    }
}
