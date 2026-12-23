package dh13c4.minhduc.backend.telegram;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/**
 * Doc va viet JSON cua Telegram Bot API cho phan nhan lenh (SRS TG4), lop thuan. Doc tin bang thu vien JSON chu khong
 * bang bieu thuc chinh quy: chu trong tin do nguoi la go duoc, doc sai cho la nham nguoi la thanh chu.
 */
final class TelegramJson {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** Mot tin toi bot. chatId rong khi muc nhan duoc khong phai tin nhan; text rong khi tin khong co chu (nhu anh). */
    record Incoming(long updateId, String chatId, String text) {
    }

    private record Updates(List<Update> result) {
    }

    private record Update(@JsonProperty("update_id") long updateId, Message message) {
    }

    private record Message(Chat chat, String text) {
    }

    private record Chat(long id) {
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
        Message message = update.message();
        return message == null || message.chat() == null
                ? new Incoming(update.updateId(), null, null)
                : new Incoming(update.updateId(), Long.toString(message.chat().id()), message.text());
    }

    /** Tham so commands cua setMyCommands: ba lenh kem mo ta, dung thu tu khai bao. */
    static String menu() {
        return JSON.writeValueAsString(Arrays.stream(TelegramCommand.values())
                .map(command -> Map.of("command", command.keyword(), "description", command.description()))
                .toList());
    }

    /** Tham so scope cua setMyCommands: menu chi hien trong cuoc tro chuyen voi chu. */
    static String chatScope(String chatId) {
        return JSON.writeValueAsString(Map.of("type", "chat", "chat_id", chatId));
    }
}
