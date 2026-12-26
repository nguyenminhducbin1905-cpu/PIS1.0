package dh13c4.minhduc.backend.reminder;

import dh13c4.minhduc.backend.instance.InstanceName;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Gui tin cho chu qua Telegram, phuong thuc sendMessage (SRS R12). Tin la chu thuong (khong parse_mode nen khong lo ky
 * tu dac biet). chat_id doc tu app_user.telegram_chat_id moi lan gui, nen tin chi co the toi dung chu. Tin dai qua gioi
 * han cua Telegram thi cat thanh nhieu tin. Ngoai ban that, moi tin mo dau bang ten moi truong, vi du "[dev]"
 * (SRS D7). Ket noi va chong lo token nam o {@link TelegramApi}.
 */
public class TelegramNotificationSender implements NotificationSender {

    static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    /** Gioi han cua mot tin Telegram (sendMessage: 1 den 4096 ky tu). */
    static final int MAX_LENGTH = 4096;

    /**
     * Thoi gian toi da cua mot lan gui (cho ket noi cong cho phan hoi). Xoa toan bo dung so nay de biet bao lau sau thi
     * mot tin nhac dang gui chac chan da xong (SRS D10), nen doi hai thoi gian cho nay thi lan kiem lai tu doi theo.
     * Tin nhac luon ngan hon gioi han, nen chi la mot tin.
     */
    public static Duration maxAttemptDuration() {
        return TelegramApi.CONNECT_TIMEOUT.plus(REQUEST_TIMEOUT);
    }

    private final TelegramApi api;
    private final Supplier<String> chatId;
    private final String heading;
    private final Duration requestTimeout;

    public TelegramNotificationSender(TelegramApi api, Supplier<String> chatId, InstanceName instance) {
        this(api, chatId, instance, REQUEST_TIMEOUT);
    }

    TelegramNotificationSender(
            TelegramApi api, Supplier<String> chatId, InstanceName instance, Duration requestTimeout) {
        this.api = api;
        this.chatId = chatId;
        this.heading = instance.heading();
        this.requestTimeout = requestTimeout;
    }

    @Override
    public SendResult send(String text) {
        String chat = chatId.get();
        if (chat == null || chat.isBlank()) {
            return SendResult.permanentError("Chưa có chat_id Telegram (APP_TELEGRAM_CHAT_ID)");
        }
        return send(chat.trim(), text, Map.of(), Map.of());
    }

    /**
     * Gui vao mot khung chat cua chu, vi du nhom co bot Claude (SRS TG8). Noi goi phai lay chat tu cau hinh, khong lay
     * tu tin nhan duoc.
     *
     * @param everyPart tham so them cho moi phan cua tin, vi du tin dang tra loi
     * @param lastPart tham so chi cho phan cuoi, vi du cac nut
     */
    public SendResult send(String chat, String text, Map<String, String> everyPart, Map<String, String> lastPart) {
        SendResult result = null;
        List<String> parts = parts(text, MAX_LENGTH - heading.length());
        for (int i = 0; i < parts.size(); i++) {
            Map<String, String> message = new HashMap<>(everyPart);
            if (i == parts.size() - 1) {
                message.putAll(lastPart);
            }
            message.put("chat_id", chat);
            message.put("text", heading + parts.get(i));
            result = api.call("sendMessage", message, requestTimeout).result();
            if (!result.isDelivered()) {
                break;
            }
        }
        return result;
    }

    /** Sua mot tin da gui. Tin da dung nhu vay san (chu bam nut hai lan) thi coi nhu xong. */
    public SendResult edit(String chat, long messageId, String text, Map<String, String> extra) {
        Map<String, String> message = new HashMap<>(extra);
        message.putAll(Map.of(
                "chat_id", chat, "message_id", Long.toString(messageId), "text", heading + text));
        SendResult edited = api.call("editMessageText", message, requestTimeout).result();
        return edited.detail() != null && edited.detail().contains("message is not modified")
                ? SendResult.delivered()
                : edited;
    }

    /** Cat theo dong thanh cac tin khong qua {@code limit} ky tu, khong bo dong nao (SRS TG5). */
    static List<String> parts(String text, int limit) {
        List<String> parts = new ArrayList<>();
        StringBuilder part = new StringBuilder();
        for (String line : text.split("\n")) {
            if (!part.isEmpty() && part.length() + 1 + line.length() > limit) {
                parts.add(part.toString());
                part.setLength(0);
            }
            if (!part.isEmpty()) {
                part.append('\n');
            }
            part.append(line);
        }
        parts.add(part.toString());
        return parts;
    }

    /** Duong goi cua chinh bot nay, de phan nhan lenh doc dung bot dang gui tin (SRS TG4). */
    public TelegramApi api() {
        return api;
    }
}
