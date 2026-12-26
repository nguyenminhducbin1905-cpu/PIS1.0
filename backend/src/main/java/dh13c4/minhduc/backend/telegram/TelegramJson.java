package dh13c4.minhduc.backend.telegram;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/**
 * Doc va viet JSON cua Telegram Bot API cho phan nhan tin (SRS TG4, TG8), lop thuan. Doc tin bang thu vien JSON chu
 * khong bang bieu thuc chinh quy: chu trong tin do nguoi la go duoc, doc sai cho la nham nguoi la thanh chu.
 */
final class TelegramJson {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /**
     * Mot tin toi bot, hoac mot lan bam nut. chatId rong khi muc nhan duoc khong phai hai loai nay; text rong khi tin
     * khong co chu (nhu anh); press chi co khi la mot lan bam nut.
     */
    record Incoming(long updateId, String chatId, String fromId, long messageId, String text, Press press) {
    }

    private record Updates(List<Update> result) {
    }

    private record Update(
            @JsonProperty("update_id") long updateId,
            Message message,
            @JsonProperty("callback_query") Callback callback) {
    }

    private record Message(
            @JsonProperty("message_id") long messageId,
            Party from,
            Party chat,
            String text,
            @JsonProperty("reply_to_message") Message repliedTo) {
    }

    private record Callback(String id, Party from, Message message, String data) {
    }

    private record Party(long id) {
    }

    private record Me(Bot result) {
    }

    private record Bot(@JsonProperty("can_read_all_group_messages") Boolean readsAll) {
    }

    private TelegramJson() {
    }

    /** Cac tin trong phan hoi cua getUpdates, theo thu tu Telegram tra ve. */
    static List<Incoming> incoming(String body) {
        return JSON.readValue(body, Updates.class).result().stream()
                .map(TelegramJson::incoming)
                .toList();
    }

    private static Incoming incoming(Update update) {
        Callback callback = update.callback();
        Message message = callback == null ? update.message() : callback.message();
        if (message == null || message.chat() == null) {
            return new Incoming(update.updateId(), null, null, 0, null, null);
        }
        Party from = callback == null ? message.from() : callback.from();
        return new Incoming(
                update.updateId(),
                Long.toString(message.chat().id()),
                from == null ? null : Long.toString(from.id()),
                message.messageId(),
                callback == null ? message.text() : null,
                callback == null ? null : press(callback));
    }

    private static Press press(Callback callback) {
        Message question = callback.message().repliedTo();
        return new Press(
                callback.id(),
                callback.data(),
                callback.message().messageId(),
                question == null ? null : question.messageId(),
                question == null ? null : question.text());
    }

    /** Bot chi thay lenh trong nhom (che do rieng tu dang bat); Telegram khong noi ro thi coi nhu khong phai. */
    static boolean seesOnlyCommands(String getMeBody) {
        return Boolean.FALSE.equals(JSON.readValue(getMeBody, Me.class).result().readsAll());
    }

    /** Tham so reply_parameters: tin nam ngay duoi tin duoc tra loi; tin do bi xoa roi thi van gui. */
    static String replyTo(long messageId) {
        return JSON.writeValueAsString(Map.of("message_id", messageId, "allow_sending_without_reply", true));
    }

    /** Tham so reply_markup: cac hang nut duoi tin. */
    static String keyboard(List<List<Button>> rows) {
        return JSON.writeValueAsString(Map.of("inline_keyboard", rows.stream()
                .map(row -> row.stream().map(TelegramJson::button).toList())
                .toList()));
    }

    private static Map<String, String> button(Button button) {
        Map<String, String> fields = new LinkedHashMap<>(Map.of("text", button.text(), "callback_data", button.data()));
        if (button.main()) {
            fields.put("style", "primary");
        }
        return fields;
    }

    /**
     * Tham so rich_message (Bot API 10.1). kind la html hoac markdown. Tat phan tu nhan ra link, @ten va lenh, de chu
     * hien dung nhu da viet.
     */
    static String rich(String kind, String content) {
        return JSON.writeValueAsString(Map.of(kind, content, "skip_entity_detection", true));
    }

    /** Tham so commands cua setMyCommands: ba lenh kem mo ta, dung thu tu khai bao. */
    static String menu() {
        return JSON.writeValueAsString(Arrays.stream(TelegramCommand.values())
                .map(command -> Map.of("command", command.keyword(), "description", command.description()))
                .toList());
    }

    /** Tham so scope cua setMyCommands: menu chi hien trong khung chat nay. */
    static String chatScope(String chatId) {
        return JSON.writeValueAsString(Map.of("type", "chat", "chat_id", chatId));
    }
}
