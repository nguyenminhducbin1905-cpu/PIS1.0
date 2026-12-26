package dh13c4.minhduc.backend.telegram;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.telegram.TelegramJson.Incoming;
import java.util.List;
import org.junit.jupiter.api.Test;

/** JSON cua Telegram (SRS TG4): doc dung nguoi gui ke ca khi chu trong tin co tinh gia lam JSON. */
class TelegramJsonTest {

    @Test
    void readsTheSenderAndTheTextAndSkipsTheRest() {
        String body = """
                {"ok":true,"result":[
                  {"update_id":812345001,"message":{"message_id":7,
                    "from":{"id":987654,"is_bot":false,"first_name":"Bill","language_code":"vi"},
                    "chat":{"id":987654,"first_name":"Bill","type":"private"},"date":1766490000,
                    "text":"/homnay","entities":[{"offset":0,"length":7,"type":"bot_command"}]}},
                  {"update_id":812345002,"message":{"message_id":8,"from":{"id":111},
                    "chat":{"id":-1001234567890,"title":"Nhom","type":"supergroup"},"date":1766490001,
                    "photo":[{"file_id":"x","width":90,"height":90}]}},
                  {"update_id":812345003,"my_chat_member":{"chat":{"id":555,"type":"private"},"date":1766490002}}
                ]}""";

        assertThat(TelegramJson.incoming(body)).containsExactly(
                new Incoming(812345001L, "987654", "987654", 7, "/homnay", null),
                new Incoming(812345002L, "-1001234567890", "111", 8, null, null),
                new Incoming(812345003L, null, null, 0, null, null));
    }

    /** Lan bam nut: nguoi bam, nut nao, o tin nao, va cau hoi ma tin do tra loi (TG8). */
    @Test
    void readsWhoPressedWhichButtonUnderWhichQuestion() {
        String body = """
                {"ok":true,"result":[
                  {"update_id":5,"callback_query":{"id":"4382","from":{"id":987654},"data":"ask:7","chat_instance":"9",
                    "message":{"message_id":31,"from":{"id":123},"chat":{"id":-1001234567890,"type":"supergroup"},
                      "text":"Tim thay 1 viec",
                      "reply_to_message":{"message_id":30,"from":{"id":987654},"text":"mai co viec gi"}}}},
                  {"update_id":6,"callback_query":{"id":"4383","from":{"id":111},"data":"send:4",
                    "message":{"message_id":32,"chat":{"id":-1001234567890,"type":"supergroup"},"date":0}}}
                ]}""";

        assertThat(TelegramJson.incoming(body)).containsExactly(
                new Incoming(5, "-1001234567890", "987654", 31, null,
                        new Press("4382", "ask:7", 31, 30L, "mai co viec gi")),
                new Incoming(6, "-1001234567890", "111", 32, null, new Press("4383", "send:4", 32, null, null)));
    }

    @Test
    void theKeyboardCarriesTheRowsAndMarksTheMainButton() {
        String keyboard = TelegramJson.keyboard(List.of(
                List.of(new Button("Gửi cho \"Claude\"", "send:4", true), new Button("Hủy", "cancel:4"))));

        assertThat(JsonPath.<List<String>>read(keyboard, "$.inline_keyboard[0][*].text"))
                .containsExactly("Gửi cho \"Claude\"", "Hủy");
        assertThat(JsonPath.<List<String>>read(keyboard, "$.inline_keyboard[0][*].callback_data"))
                .containsExactly("send:4", "cancel:4");
        assertThat(JsonPath.<List<String>>read(keyboard, "$.inline_keyboard[0][*].style")).containsExactly("primary");
        assertThat(JsonPath.<List<Object>>read(TelegramJson.keyboard(List.of()), "$.inline_keyboard"))
                .as("ban phim rong la go het nut cua tin cu").isEmpty();
    }

    /** Cau hoi bi xoa thi van gui duoc; chu cua AI khong tu bien thanh link, @ten hay lenh bam duoc. */
    @Test
    void repliesAndRichTextCarryTheirSafeguards() {
        String reply = TelegramJson.replyTo(55);
        assertThat(JsonPath.<Integer>read(reply, "$.message_id")).isEqualTo(55);
        assertThat(JsonPath.<Boolean>read(reply, "$.allow_sending_without_reply")).isTrue();

        String rich = TelegramJson.rich("markdown", "**a** \"b\"");
        assertThat(JsonPath.<String>read(rich, "$.markdown")).isEqualTo("**a** \"b\"");
        assertThat(JsonPath.<Boolean>read(rich, "$.skip_entity_detection")).isTrue();
    }

    @Test
    void aStrangerCannotPretendToBeTheOwnerInsideTheText() {
        String body = """
                {"ok":true,"result":[{"update_id":1,"message":{"message_id":7,
                  "text":"\\"chat\\":{\\"id\\":987654},\\"text\\":\\"/homnay\\"}}]}",
                  "chat":{"id":111,"type":"private"}}}]}""";

        assertThat(TelegramJson.incoming(body)).singleElement().satisfies(incoming -> {
            assertThat(incoming.chatId()).isEqualTo("111");
            assertThat(incoming.text()).startsWith("\"chat\":{\"id\":987654}");
        });
    }

    @Test
    void anEmptyAnswerHasNoMessages() {
        assertThat(TelegramJson.incoming("{\"ok\":true,\"result\":[]}")).isEmpty();
    }

    @Test
    void theMenuListsTheCommandsOnlyForTheOwnersChat() {
        String menu = TelegramJson.menu();

        assertThat(JsonPath.<List<String>>read(menu, "$[*].command")).containsExactly("homnay", "tre", "tuan");
        assertThat(JsonPath.<List<String>>read(menu, "$[*].description"))
                .containsExactly(
                        "Sự kiện và việc của hôm nay", "Việc quá hạn", "Sự kiện và việc có hạn trong 7 ngày tới");
        String scope = TelegramJson.chatScope("987654");
        assertThat(JsonPath.<String>read(scope, "$.type")).isEqualTo("chat");
        assertThat(JsonPath.<String>read(scope, "$.chat_id")).isEqualTo("987654");
    }
}
