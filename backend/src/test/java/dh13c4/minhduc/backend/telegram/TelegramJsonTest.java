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
                  {"update_id":812345002,"message":{"message_id":8,
                    "chat":{"id":-1001234567890,"title":"Nhom","type":"supergroup"},"date":1766490001,
                    "photo":[{"file_id":"x","width":90,"height":90}]}},
                  {"update_id":812345003,"my_chat_member":{"chat":{"id":555,"type":"private"},"date":1766490002}}
                ]}""";

        assertThat(TelegramJson.incoming(body)).containsExactly(
                new Incoming(812345001L, "987654", "/homnay"),
                new Incoming(812345002L, "-1001234567890", null),
                new Incoming(812345003L, null, null));
    }

    @Test
    void aStrangerCannotPretendToBeTheOwnerInsideTheText() {
        String body = """
                {"ok":true,"result":[{"update_id":1,"message":{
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
