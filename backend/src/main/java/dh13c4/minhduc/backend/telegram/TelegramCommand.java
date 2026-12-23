package dh13c4.minhduc.backend.telegram;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ba lenh chi doc cua bot (SRS TG1). Ten va mo ta khai bao mot lan o day, dung chung cho cu phap, tin huong dan va menu
 * lenh cua Telegram.
 */
enum TelegramCommand {
    TODAY("homnay", "Sự kiện và việc của hôm nay"),
    OVERDUE("tre", "Việc quá hạn"),
    NEXT_DAYS("tuan", "Sự kiện và việc có hạn trong 7 ngày tới");

    /** Ca tin la mot lenh; trong nhom, Telegram them ten bot vao sau ("/homnay@TenBot"). */
    private static final Pattern SYNTAX = Pattern.compile("/(\\w+)(?:@\\w+)?");

    private final String keyword;
    private final String description;

    TelegramCommand(String keyword, String description) {
        this.keyword = keyword;
        this.description = description;
    }

    String keyword() {
        return keyword;
    }

    String description() {
        return description;
    }

    /**
     * Doc lenh tu chu cua tin (SRS TG3), khong phan biet hoa thuong. Lenh khong nhan tham so: "/homnay mai" la sai cu
     * phap, de chu khong tuong bot da hieu chu "mai". Khong phai lenh thi rong.
     */
    static Optional<TelegramCommand> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        Matcher matcher = SYNTAX.matcher(text.strip().toLowerCase(Locale.ROOT));
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(command -> command.keyword.equals(matcher.group(1))).findFirst();
    }
}
