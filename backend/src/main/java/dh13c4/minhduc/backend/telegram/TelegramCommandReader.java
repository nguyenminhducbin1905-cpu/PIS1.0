package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramApi.Reply;
import dh13c4.minhduc.backend.telegram.TelegramJson.Incoming;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;

/**
 * Doc tin gui cho bot bang long polling va tra loi lenh cua chu (SRS TG2 den TG6). Mot luong, mot vong lap: hoi
 * getUpdates, Telegram giu cau hoi toi khi co tin hoac het {@link #POLL_TIMEOUT}, tra loi xong moi hoi tiep.
 *
 * <p>Cau tra loi di qua {@link NotificationSender}, tuc la luon toi chat_id cua chu: ke ca khi doc nham nguoi gui thi
 * nguoi la cung khong nhan duoc gi.
 */
@Slf4j
final class TelegramCommandReader implements Runnable {

    static final Duration POLL_TIMEOUT = Duration.ofSeconds(30);
    /** Cho them ngoai POLL_TIMEOUT, de duong truyen cham khong bi tinh la loi. */
    private static final Duration ANSWER_TIMEOUT = Duration.ofSeconds(10);
    static final Duration FIRST_RETRY = Duration.ofSeconds(5);
    static final Duration MAX_RETRY = Duration.ofMinutes(5);

    private final TelegramApi api;
    private final NotificationSender sender;
    private final Supplier<String> ownerChatId;
    private final Function<TelegramCommand, String> answers;

    /** Tin tiep theo can doc; goi getUpdates voi so nay cung la xac nhan da doc cac tin truoc do. 0: tu tin cu nhat. */
    private long nextOffset;
    private Duration retryWait = Duration.ZERO;
    private String lastError;
    private boolean menuShown;

    TelegramCommandReader(
            TelegramApi api,
            NotificationSender sender,
            Supplier<String> ownerChatId,
            Function<TelegramCommand, String> answers) {
        this.api = api;
        this.sender = sender;
        this.ownerChatId = ownerChatId;
        this.answers = answers;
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
                            "allowed_updates", "[\"message\"]"),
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
        // Lay tu chinh loat nay, khong so voi so cu: sau mot tuan khong co tin, Telegram danh so lai ngau nhien, so moi co
        // the nho hon.
        nextOffset = batch.getLast().updateId() + 1;

        Set<String> strangers = new LinkedHashSet<>();
        Set<Optional<TelegramCommand>> asked = new LinkedHashSet<>();
        for (Incoming incoming : batch) {
            if (incoming.chatId() == null) {
                continue;
            }
            if (incoming.chatId().equals(owner)) {
                asked.add(TelegramCommand.parse(incoming.text()));
            } else {
                strangers.add(incoming.chatId());
            }
        }
        if (!strangers.isEmpty()) {
            log.warn("Bo qua tin Telegram tu chat_id la: {}", strangers);
        }
        asked.forEach(this::reply);
    }

    private void reply(Optional<TelegramCommand> command) {
        String name = command.map(known -> "/" + known.keyword()).orElse("(khong phai lenh)");
        for (String part : TelegramMessages.split(textFor(command, name))) {
            SendResult sent = sender.send(part);
            if (!sent.isDelivered()) {
                log.warn("Khong gui duoc tra loi cho {}: {}", name, sent.detail());
                return;
            }
        }
        log.info("Da tra loi tin Telegram {}", name);
    }

    private String textFor(Optional<TelegramCommand> command, String name) {
        try {
            return command.map(answers).orElseGet(TelegramMessages::help);
        } catch (RuntimeException error) {
            log.error("Khong doc duoc du lieu cho lenh Telegram {}", name, error);
            return TelegramMessages.FAILED;
        }
    }

    /**
     * Dat menu lenh trong khung chat cua chu, mot lan moi khi app khoi dong, sau lan doc duoc dau tien (luc do da co
     * mang). Telegram tu luu menu, nen loi thi chi ghi log: menu cu van con.
     */
    private void showMenuOnce() {
        if (menuShown) {
            return;
        }
        menuShown = true;
        Reply reply = api.call(
                "setMyCommands",
                Map.of("commands", TelegramJson.menu(), "scope", TelegramJson.chatScope(ownerChatId.get())),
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
