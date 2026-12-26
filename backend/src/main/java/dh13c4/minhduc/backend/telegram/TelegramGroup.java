package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.NotificationSender;
import dh13c4.minhduc.backend.reminder.ReminderRules.AttemptResult;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.reminder.TelegramApi;
import dh13c4.minhduc.backend.reminder.TelegramApi.Reply;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Nhom gom chu, bot PIS va bot Claude (SRS TG8). PIS cam token cua ca hai: bot PIS doc tin va giu cua, bot Claude chi
 * dang cau tra loi. Khong noi nao doc tin bang bot Claude, nen Claude khong thay gi trong nhom.
 *
 * <p>So cua nhom va cua chu lay tu cau hinh, khong bao gio lay tu tin nhan duoc. Khong khai nhom thi moi thu van o
 * khung chat rieng nhu truoc.
 */
@Slf4j
@Component
public class TelegramGroup {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    /** Nhom lon (supergroup) co so bat dau bang -100. */
    private static final String SUPERGROUP = "-100\\d{9,}";
    /** Doan ma trong Markdown: khoi ```, hoac chu tren mot dong giua hai cum dau ` dai bang nhau. */
    private static final Pattern CODE = Pattern.compile(
            "(?ms)^[ \\t]*```.*?(?:^[ \\t]*```|\\z)|(?<![\\\\`])(`+)(?!`)[^\\n]*?(?<!`)\\1(?!`)");
    /** Cho bat dau mot anh hoac mot the HTML. */
    private static final Pattern MARKUP = Pattern.compile("(?<!\\\\)(!\\[|<(?=[A-Za-z/!?]))");

    private final String id;
    private final TelegramNotificationSender pis;
    private final TelegramApi claude;
    private final InstanceName instance;

    TelegramGroup(
            NotificationSender sender,
            InstanceName instance,
            @Value("${app.telegram.group-id}") String groupId,
            @Value("${app.telegram.claude-bot-token}") String claudeBotToken,
            @Value("${app.telegram.bot-token}") String botToken,
            @Value("${app.telegram.chat-id}") String ownerId,
            @Value("${app.telegram.api-base-url}") String apiBaseUrl) {
        this.instance = instance;
        if (groupId.isBlank() && claudeBotToken.isBlank() || !(sender instanceof TelegramNotificationSender telegram)) {
            this.id = null;
            this.pis = null;
            this.claude = null;
            return;
        }
        require(!groupId.isBlank() && !claudeBotToken.isBlank(),
                "APP_TELEGRAM_GROUP_ID va APP_TELEGRAM_CLAUDE_BOT_TOKEN phai co cung nhau");
        require(groupId.trim().matches("-\\d+"), "APP_TELEGRAM_GROUP_ID phai la so cua nhom, bat dau bang dau tru");
        require(ownerId.trim().matches("\\d+"),
                "Dung nhom thi APP_TELEGRAM_CHAT_ID phai la so tai khoan cua chu, de PIS biet tin nao la cua chu");
        require(TelegramApi.isToken(claudeBotToken.trim()),
                "APP_TELEGRAM_CLAUDE_BOT_TOKEN sai dinh dang (mong doi <so>:<chu so>, lay tu BotFather)");
        require(!claudeBotToken.trim().equals(botToken.trim()),
                "APP_TELEGRAM_CLAUDE_BOT_TOKEN phai la mot bot khac bot PIS");
        this.id = groupId.trim();
        this.pis = telegram;
        this.claude = new TelegramApi(apiBaseUrl.trim(), claudeBotToken.trim());
    }

    private static void require(boolean right, String otherwise) {
        if (!right) {
            throw new IllegalStateException(otherwise + ". Xem README, muc Nhom co bot Claude.");
        }
    }

    public boolean exists() {
        return id != null;
    }

    String id() {
        return id;
    }

    /** PIS tra loi ngay duoi tin cua chu. */
    SendResult say(long replyTo, String text, List<List<Button>> buttons) {
        return pis.send(id, text, replying(replyTo), buttons(buttons));
    }

    /** PIS dang mot tin co phan gap lai duoc. */
    public SendResult show(long replyTo, FoldedText text, List<List<Button>> buttons) {
        Map<String, String> message = new HashMap<>(replying(replyTo));
        message.putAll(buttons(buttons));
        message.putAll(Map.of("chat_id", id, "rich_message", html(text)));
        SendResult shown = pis.api().call("sendRichMessage", message, TIMEOUT).result();
        return refused(shown) ? say(replyTo, text.plain(), buttons) : shown;
    }

    /** PIS sua tin da dang; khong sua duoc thi dang tin moi, de chu van thay. */
    public SendResult change(Press press, FoldedText text, List<List<Button>> buttons) {
        SendResult changed = pis.api().call("editMessageText", Map.of(
                "chat_id", id,
                "message_id", Long.toString(press.messageId()),
                "rich_message", html(text),
                "reply_markup", TelegramJson.keyboard(buttons)), TIMEOUT).result();
        return refused(changed) ? show(press.replyTo(), text, buttons) : changed;
    }

    /** Hien "Claude dang go", Telegram tu tat sau 5 giay. Cung la cach biet bot Claude co nhan duoc vao nhom khong. */
    public SendResult claudeTyping() {
        return claude.call("sendChatAction", Map.of("chat_id", id, "action", "typing"), TIMEOUT).result();
    }

    /**
     * Bot Claude dang cau tra loi, viet bang Markdown (co bang). Telegram khong nhan ban co dinh dang thi dang chu
     * thuong: cau tra loi da mat tien, khong duoc de mat.
     */
    public SendResult claudeSays(long replyTo, String markdown) {
        // Nhom thuong: moi bot danh so tin mot kieu, nen so cua cau hoi ma bot PIS thay khong dung voi bot Claude.
        Map<String, String> reply = id.matches(SUPERGROUP) ? replying(replyTo) : Map.of();
        Map<String, String> message = new HashMap<>(reply);
        String heading = instance.heading().isEmpty() ? "" : instance.heading().strip() + "\n\n";
        message.putAll(Map.of(
                "chat_id", id, "rich_message", TelegramJson.rich("markdown", heading + harmless(markdown))));
        SendResult said = claude.call("sendRichMessage", message, TIMEOUT).result();
        return refused(said)
                ? new TelegramNotificationSender(claude, () -> id, instance).send(id, markdown, reply, Map.of())
                : said;
    }

    /** Hai bot da dung cho chua. Chi ghi log, de khi bot im lang thi biet vi sao. */
    void check() {
        Reply me = pis.api().call("getMe", Map.of(), TIMEOUT);
        if (me.ok() && TelegramJson.seesOnlyCommands(me.body())) {
            log.warn("Bot PIS chi thay lenh trong nhom, khong thay cau hoi thuong, tru khi bot la quan tri nhom. Tat"
                    + " Group Privacy cua bot trong BotFather roi them lai bot vao nhom (README, muc Nhom co bot"
                    + " Claude).");
        }
        SendResult claudeInGroup = claude.call("getChat", Map.of("chat_id", id), TIMEOUT).result();
        if (claudeInGroup.isDelivered()) {
            log.info("Nhom Telegram: bot Claude da o trong nhom");
        } else {
            log.warn("Bot Claude chua nhan duoc vao nhom: {}", claudeInGroup.detail());
        }
    }

    /** Telegram tu choi han (vi du khong hieu dinh dang), khac voi loi mang hay qua tai. */
    private static boolean refused(SendResult result) {
        return result.result() == AttemptResult.PERMANENT_ERROR;
    }

    private String html(FoldedText text) {
        return TelegramJson.rich("html", text.html(instance.heading()));
    }

    private static Map<String, String> replying(long messageId) {
        return Map.of("reply_parameters", TelegramJson.replyTo(messageId));
    }

    private static Map<String, String> buttons(List<List<Button>> rows) {
        return rows.isEmpty() ? Map.of() : Map.of("reply_markup", TelegramJson.keyboard(rows));
    }

    /**
     * Nhu trang web (components/ui/markdown.tsx): HTML va anh AI viet ra khong duoc chay hay tu tai tu ben ngoai, nen
     * danh dau de Telegram hien chung nhu chu. Doan ma thi Telegram da hien nguyen van, sua vao la sai ma.
     */
    static String harmless(String markdown) {
        StringBuilder safe = new StringBuilder();
        Matcher code = CODE.matcher(markdown);
        int from = 0;
        while (code.find()) {
            safe.append(asWords(markdown.substring(from, code.start()))).append(code.group());
            from = code.end();
        }
        return safe.append(asWords(markdown.substring(from))).toString();
    }

    private static String asWords(String text) {
        return MARKUP.matcher(text).replaceAll("\\\\$1");
    }
}
