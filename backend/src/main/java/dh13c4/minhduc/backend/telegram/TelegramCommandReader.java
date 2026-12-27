package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramApi.Reply;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import dh13c4.minhduc.backend.telegram.TelegramJson.Incoming;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;

/**
 * Doc tin gui cho bot bang long polling va tra loi chu (SRS TG2 den TG8, QG2). Mot luong, mot vong lap: hoi
 * getUpdates, Telegram giu cau hoi toi khi co tin hoac het {@link #POLL_TIMEOUT}, tra loi xong moi hoi tiep.
 *
 * <p>Cau tra loi chi co hai noi de toi: khung chat rieng cua chu va nhom cua chu
 * ({@link TelegramGroup}), ca hai lay tu cau hinh. Ke ca khi doc nham nguoi gui thi nguoi la cung khong nhan duoc gi.
 */
@Slf4j
final class TelegramCommandReader implements Runnable {

    static final Duration POLL_TIMEOUT = Duration.ofSeconds(30);
    /** Cho them ngoai POLL_TIMEOUT, de duong truyen cham khong bi tinh la loi. */
    private static final Duration ANSWER_TIMEOUT = Duration.ofSeconds(10);
    static final Duration FIRST_RETRY = Duration.ofSeconds(5);
    static final Duration MAX_RETRY = Duration.ofMinutes(5);

    /** Noi tra loi. Tach khoi vong doc de vong doc khong can biet den du lieu hay AI. */
    interface Desk {

        BotAnswer answer(TelegramAsk ask);

        /** Cac hang nut duoi cau tra loi trong nhom. */
        default List<List<Button>> under(String question, BotAnswer answer) {
            return List.of();
        }

        /** Chu bam mot nut trong nhom; xem {@link ClaudeButtons#pressed}. */
        default String pressed(Press press) {
            return null;
        }

        /** Chu bam mot nut cua ban nhap thay doi (TG9): noi dung moi cua tin do; rong khi la nut khac. */
        default Optional<BotAnswer> changed(Press press) {
            return Optional.empty();
        }

        /** Chu goi Claude bang loi trong nhom; xem {@link ClaudeButtons#called}. */
        default String called(String question, long messageId) {
            return null;
        }
    }

    /** Mot dieu chu hoi, o khung chat rieng hay trong nhom. */
    private record Asked(Object topic, boolean inGroup) {
    }

    private final TelegramApi api;
    private final TelegramNotificationSender sender;
    private final TelegramGroup group;
    private final Supplier<String> ownerChatId;
    private final Desk desk;

    /** Tin tiep theo can doc; goi getUpdates voi so nay cung la xac nhan da doc cac tin truoc do. 0: tu tin cu nhat. */
    private long nextOffset;
    private Duration retryWait = Duration.ZERO;
    private String lastError;
    private boolean menuShown;

    TelegramCommandReader(
            TelegramApi api,
            TelegramNotificationSender sender,
            TelegramGroup group,
            Supplier<String> ownerChatId,
            Desk desk) {
        this.api = api;
        this.sender = sender;
        this.group = group;
        this.ownerChatId = ownerChatId;
        this.desk = desk;
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            Duration wait = poll();
            try {
                Thread.sleep(wait);
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Mot vong doc va tra loi. Tra ve thoi gian cho truoc vong sau: 0 khi doc duoc, tang dan khi loi (TG6). */
    Duration poll() {
        try {
            Reply reply = api.call(
                    "getUpdates",
                    Map.of(
                            "offset", Long.toString(nextOffset),
                            "timeout", Long.toString(POLL_TIMEOUT.toSeconds()),
                            "allowed_updates", "[\"message\",\"callback_query\"]"),
                    POLL_TIMEOUT.plus(ANSWER_TIMEOUT));
            if (Thread.currentThread().isInterrupted()) {
                return Duration.ZERO;
            }
            if (!reply.ok()) {
                return failed(reply.result().detail(), reply.result().retryAfter());
            }
            answer(TelegramJson.incoming(reply.body()));
            showMenuOnce();
            if (lastError != null) {
                log.info("Da doc lai duoc lenh Telegram");
                lastError = null;
            }
            retryWait = Duration.ZERO;
            return Duration.ZERO;
        } catch (RuntimeException error) {
            // Vi du CSDL dang tat. Neu chua kip doi nextOffset thi vong sau doc lai dung cac tin nay.
            return failed("Loi noi bo (" + error.getClass().getSimpleName() + ")", null);
        }
    }

    private void answer(List<Incoming> batch) {
        if (batch.isEmpty()) {
            return;
        }
        String owner = ownerChatId.get();
        // Lay tu chinh loat nay, khong so voi so cu: sau mot tuan khong co tin, Telegram danh so lai ngau nhien, so moi
        // co the nho hon.
        nextOffset = batch.getLast().updateId() + 1;

        Set<String> strangers = new LinkedHashSet<>();
        // Theo thu tu chu nhan. Cung mot dieu hoi hai lan thi lam mot lan, tra loi vao tin sau cung.
        Map<Object, Runnable> work = new LinkedHashMap<>();
        for (Incoming incoming : batch) {
            if (incoming.chatId() == null) {
                continue;
            }
            boolean inGroup = group.exists() && incoming.chatId().equals(group.id());
            String from = inGroup ? incoming.fromId() : incoming.chatId();
            if (owner == null || !owner.equals(from)) {
                strangers.add(from);
            } else if (incoming.press() != null) {
                work.put(incoming.press(), () -> press(incoming.press(), inGroup ? group.id() : owner));
            } else if (!inGroup || incoming.text() != null) {
                // Trong nhom, tin khong co chu thuong la cua chinh Telegram, vi du "da them bot vao nhom".
                TelegramAsk ask = TelegramAsk.of(incoming.text());
                work.put(new Asked(ask.topic(), inGroup),
                        () -> reply(ask, inGroup ? group.id() : owner, incoming.messageId()));
            }
        }
        if (!strangers.isEmpty()) {
            log.warn("Bo qua tin Telegram tu chat_id la: {}", strangers);
        }
        work.values().forEach(Runnable::run);
    }

    private void press(Press press, String chat) {
        String notice = null;
        try {
            Optional<BotAnswer> changed = desk.changed(press);
            if (changed.isPresent()) {
                show(changed.get(), press, chat);
            } else {
                notice = desk.pressed(press);
            }
        } catch (RuntimeException error) {
            log.error("Khong lam duoc viec cua nut Telegram {}", press.data(), error);
            notice = ButlerMessages.FAILED;
        }
        Map<String, String> received = new HashMap<>(Map.of("callback_query_id", press.id()));
        if (notice != null) {
            received.putAll(Map.of("text", notice, "show_alert", "true"));
        }
        // Khong bao thi nut quay mai. Bao khong duoc (lan bam da qua cu) thi thoi.
        api.call("answerCallbackQuery", received, ANSWER_TIMEOUT);
        log.info("Da xu ly nut Telegram {}", press.data());
    }

    /** Thay tin co nut bang noi dung moi; khong sua duoc thi nhan tin moi, de chu biet da ghi hay chua. */
    private void show(BotAnswer answer, Press press, String chat) {
        SendResult edited = sender.edit(chat, press.messageId(), answer.text(), markup(answer.buttons()));
        if (!edited.isDelivered()) {
            sender.send(chat, answer.text(), Map.of(), markup(answer.buttons()));
        }
    }

    private static Map<String, String> markup(List<List<Button>> rows) {
        return rows.isEmpty() ? Map.of() : Map.of("reply_markup", TelegramJson.keyboard(rows));
    }

    private void reply(TelegramAsk ask, String chat, long messageId) {
        if (ask.takesAWhile()) {
            // Hoi AI mat vai giay: hien "dang go" trong khung chat. Telegram tu tat sau 5 giay hoac khi co tin.
            api.call("sendChatAction", Map.of("chat_id", chat, "action", "typing"), ANSWER_TIMEOUT);
        }
        boolean inGroup = group.exists() && chat.equals(group.id());
        BotAnswer answer;
        if (inGroup && ask.claude() != null && !ask.claude().isEmpty()) {
            String problem = callClaude(ask.claude(), messageId);
            if (problem == null) {
                log.info("Da tra loi tin Telegram {}", ask.name());
                return;
            }
            answer = BotAnswer.withoutAi(problem);
        } else {
            answer = answerFor(ask);
        }
        SendResult sent = inGroup
                ? group.say(messageId, answer.text(),
                        Stream.concat(answer.buttons().stream(), desk.under(ask.text(), answer).stream()).toList())
                : sender.send(chat, answer.text(), Map.of(), markup(answer.buttons()));
        if (sent.isDelivered()) {
            log.info("Da tra loi tin Telegram {}", ask.name());
        } else {
            log.warn("Khong gui duoc tra loi cho {}: {}", ask.name(), sent.detail());
        }
    }

    private String callClaude(String question, long messageId) {
        try {
            return desk.called(question, messageId);
        } catch (RuntimeException error) {
            log.error("Khong mo duoc ban xem truoc cho Claude", error);
            return ButlerMessages.FAILED;
        }
    }

    private BotAnswer answerFor(TelegramAsk ask) {
        try {
            return desk.answer(ask);
        } catch (RuntimeException error) {
            log.error("Khong doc duoc du lieu cho tin Telegram {}", ask.name(), error);
            return BotAnswer.withoutAi(ButlerMessages.FAILED);
        }
    }

    /**
     * Dat menu lenh trong khung chat cua chu, mot lan moi khi app khoi dong, sau lan doc duoc dau tien (luc do da co
     * mang). Telegram tu luu menu, nen loi thi chi ghi log: menu cu van con. Co nhom thi dat ca trong nhom, va xem hai
     * bot da dung cho chua.
     */
    private void showMenuOnce() {
        String owner = ownerChatId.get();
        if (menuShown || owner == null) {
            return;
        }
        menuShown = true;
        showMenu(owner);
        if (group.exists()) {
            showMenu(group.id());
            group.check();
        }
    }

    private void showMenu(String chat) {
        Reply reply = api.call(
                "setMyCommands",
                Map.of("commands", TelegramJson.menu(), "scope", TelegramJson.chatScope(chat)),
                ANSWER_TIMEOUT);
        if (!reply.ok()) {
            log.warn("Khong dat duoc menu lenh Telegram: {}", reply.result().detail());
        }
    }

    /**
     * Cho 5 giay, gap doi moi lan loi lien tiep, toi da 5 phut; Telegram doi cho lau hon thi theo Telegram. Chi ghi log
     * khi loi khac lan truoc, de mat mang ca dem khong day log.
     */
    private Duration failed(String error, Duration requested) {
        retryWait = retryWait.isZero() ? FIRST_RETRY : retryWait.multipliedBy(2);
        if (retryWait.compareTo(MAX_RETRY) > 0) {
            retryWait = MAX_RETRY;
        }
        if (!error.equals(lastError)) {
            log.warn("Khong doc duoc lenh Telegram: {}. Tu thu lai.", error);
            lastError = error;
        }
        return requested != null && requested.compareTo(retryWait) > 0 ? requested : retryWait;
    }
}
