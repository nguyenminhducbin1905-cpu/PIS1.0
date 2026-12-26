package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.ai.QuestionReader.wholeWords;
import static dh13c4.minhduc.backend.common.VietnameseText.stripMarks;

import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Doc ngay gio trong mot cau nho ghi so (SRS TG9), lop thuan, va tra lai phan chu con lai (thuong la ten). Ngay thi
 * dung lai {@link QuestionReader}, ban da do trong thuc nghiem; o day chi them gio trong ngay.
 */
final class WhenReader {

    /**
     * @param from null khi cau khong noi ngay; to khac from khi la nhieu ngay
     * @param start null khi cau khong noi gio; end null khi khong noi gio ket thuc, som hon start khi qua dem
     */
    record When(LocalDate from, LocalDate to, LocalTime start, LocalTime end, boolean allDay) {

        boolean isEmpty() {
            return from == null && start == null && !allDay;
        }

        boolean manyDays() {
            return from != null && !from.equals(to);
        }
    }

    /** @param rest phan khong phai ngay gio, da bo cac chu noi canh do nhu "lúc", "vào" */
    record Found(When when, String rest) {
    }

    /** Gio nhu chu viet. "05:30" co so 0 dung dau thi da ro la buoi sang. */
    private record Said(int hour, int minute, String part, boolean leadingZero) {

        Said in(String otherPart) {
            return part != null ? this : new Said(hour, minute, otherPart, leadingZero);
        }
    }

    private static final String PARTS = "sáng|trưa|chiều|tối|đêm";
    private static final String TO = "(?:\\s?[-–]\\s?|\\s(?:cho )?(?:đến|tới)\\s)";
    /** Dung vao cho vua lay ngay gio ra, de biet chu noi nao dung canh do. */
    private static final String MARK = "\u0001";
    private static final int LONGEST_DATE = 10;
    /** Tim cho cua ngay toi bay nhieu lan khong duoc thi hoi lai: tin dai lap chu "mai" se lam bot dung im rat lau. */
    private static final int MOST_TRIES = 20;

    private static final Pattern RANGE = pattern(
            "(?<!thứ )(?<!thu )(?<!ngày )(?<!ngay )(?:" + clock("a") + "|(?<bare>\\d{1,2}))" + TO + clock("b"));
    private static final Pattern ONE = pattern(clock("a"));
    /** "chiều mai 3h", "tối thứ Ba lúc 8h": buoi noi truoc ngay. */
    private static final Pattern PART_FIRST =
            pattern("(" + PARTS + ") (?:nay|mai|mốt|thứ|chủ nhật|ngày|hôm|lúc|\\d.*)");
    private static final Pattern ALL_DAY = pattern("(?:cả|nguyên) ngày");
    private static final Pattern RANGE_WORD = pattern("đến|tới|[-–]");
    private static final Pattern BEFORE_MARK = Pattern.compile(
            wholeWords("vào|lúc|từ|hạn chót|hạn nộp|đến hạn|hạn|deadline|trước|ngày|hôm|buổi|khoảng|sang|đến|tới|là"
                    + "|bắt đầu|mỗi|" + PARTS) + "[\\s,:]*" + MARK, flags());
    /** "9h mai đi": chu "đi" cuoi cau chi la giuc. */
    private static final Pattern AFTER_MARK =
            Pattern.compile(MARK + "[\\s,]*" + wholeWords(PARTS + "|đi(?=\\s*$)"), flags());
    /** Chu viet cach sau "15 giờ" ma theo sau la mot trong cac chu nay thi la phut; "9h 20 tháng 12" thi khong. */
    private static final String AFTER_MINUTES = "\\s?(?:phút|ph|p|')(?!\\w)|[\\s.]*$|[,;]|\\s(?:" + PARTS + "|mai|mốt"
            + "|hôm|thứ|chủ nhật|ngày(?! (?:nữa|sau|tới))|đến|tới|\\d{1,2}/\\d)";

    private WhenReader() {
    }

    /** Cau co noi mot gio trong ngay, vi du "9h" hay "15:30". */
    static boolean saysATime(String text) {
        return ONE.matcher(text).find();
    }

    static Found read(String said, LocalDate today) {
        String text = pattern("t([2-7])").matcher(said).replaceAll("thứ $1");
        text = pattern("cn").matcher(text).replaceAll("Chủ nhật");
        text = pattern("hnay").matcher(text).replaceAll("hôm nay").replaceAll("\\s+", " ").strip();

        Matcher whole = ALL_DAY.matcher(text);
        boolean allDay = whole.find();
        text = whole.replaceAll(MARK);

        Matcher partFirst = PART_FIRST.matcher(text);
        String part = partFirst.find() ? partFirst.group(1) : null;
        LocalTime start = null;
        LocalTime end = null;
        Matcher range = RANGE.matcher(text);
        Matcher one = ONE.matcher(text);
        if (range.find()) {
            Said to = said(range, "b");
            Said from = range.group("bare") != null
                    ? new Said(Integer.parseInt(range.group("bare")), 0, null, false)
                    : said(range, "a");
            // "3 đến 5h chiều": buoi noi mot lan cho ca hai dau.
            start = resolve(from.in(to.part() != null && from.hour() <= to.hour() ? to.part() : part));
            end = to.part() != null ? resolve(to) : after(start, to);
            text = without(text, range.start(), range.end());
        } else if (one.find()) {
            start = resolve(said(one, "a").in(part));
            text = without(text, one.start(), one.end());
        }
        if (ONE.matcher(text).find()) {
            throw new Unclear("Câu này có nhiều giờ quá nên tôi không chắc. Cậu ghi một giờ, hoặc \"15h đến 16h30\".");
        }
        if (allDay && start != null) {
            throw new Unclear("Cả ngày hay lúc " + start + "? Cậu ghi một thôi giúp tôi.");
        }

        List<DateSpan> spans = QuestionReader.times(text, today, false);
        if (spans.size() > 1) {
            throw new Unclear("Câu này có nhiều ngày quá nên tôi không chắc. Cậu ghi một ngày thôi giúp tôi.");
        }
        DateSpan days = null;
        if (!spans.isEmpty()) {
            int[] place = place(spans.getFirst(), text, today);
            days = days(spans.getFirst(), text.substring(place[0], place[1]));
            text = without(text, place[0], place[1]);
        }
        return new Found(new When(days == null ? null : days.from(), days == null ? null : days.to(), start, end,
                allDay), rest(text));
    }

    // ---- Gio ----

    /** "15h", "15h30", "15 giờ 30 phút", "15:30", "3h rưỡi", "3h kém 10", kem buoi neu co. */
    private static String clock(String name) {
        String unit = "(?:\\s?(?:phút|ph|p|'))?";
        String minutes = "(?:(?<" + name + "m>[0-5]\\d|\\s[0-5]\\d(?=" + AFTER_MINUTES + "))" + unit
                + "|(?<" + name + "half>\\s?rưỡi)|\\ském\\s(?<" + name + "less>\\d{1,2})" + unit + ")?";
        return "(?<" + name + ">\\d{1,2})(?:\\s?(?:giờ|h)" + minutes + "|:(?<" + name + "colon>[0-5]\\d))"
                + "(?:\\s(?<" + name + "part>" + PARTS + ")(?! (?:nay|mai|qua)))?";
    }

    private static Said said(Matcher found, String name) {
        int hour = Integer.parseInt(found.group(name));
        String minute = found.group(name + "m") != null ? found.group(name + "m") : found.group(name + "colon");
        int minutes = minute != null ? Integer.parseInt(minute.strip()) : found.group(name + "half") != null ? 30 : 0;
        if (found.group(name + "less") != null) {
            hour--;
            minutes = 60 - Integer.parseInt(found.group(name + "less"));
        }
        return new Said(hour, minutes, found.group(name + "part"), found.group(name).startsWith("0"));
    }

    private static LocalTime resolve(Said said) {
        int hour = said.hour();
        if (said.part() != null && hour <= 12) {
            hour = switch (stripMarks(said.part())) {
                case "sang" -> hour == 12 ? unclear(said) : hour;
                case "trua" -> hour <= 2 ? hour + 12 : hour;
                case "chieu" -> hour % 12 + 12;
                // "12h đêm", "2h đêm" la dem nay hay rang sang mai thi moi nguoi noi mot kieu.
                default -> hour < 5 || hour == 12 ? unclear(said) : hour + 12;
            };
        } else if (said.part() == null && hour >= 1 && hour <= 6 && !said.leadingZero()) {
            throw new Unclear(hour + "h sáng hay " + (hour + 12) + "h? Cậu nhắn lại cả câu, ghi rõ giờ giúp tôi.");
        }
        return time(hour, said.minute());
    }

    /** Gio cuoi khong noi buoi thi tinh tiep tu gio dau: "3h chiều đến 5h", "9h đến 3h"; "22h đến 2h" thi qua dem. */
    private static LocalTime after(LocalTime start, Said to) {
        LocalTime end = time(to.hour(), to.minute());
        LocalTime later = end.plusHours(12);
        return !end.isAfter(start) && to.hour() < 12 && later.isAfter(start) ? later : end;
    }

    private static int unclear(Said said) {
        throw new Unclear("Tôi không chắc \"" + said.hour() + "h " + said.part().toLowerCase()
                + "\" là mấy giờ. Cậu nhắn lại cả câu, ghi giờ kiểu 0h đến 23h giúp tôi.");
    }

    private static LocalTime time(int hour, int minute) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new Unclear("Tôi không đọc được giờ trong câu này. Cậu ghi giờ kiểu 0h đến 23h giúp tôi.");
        }
        return LocalTime.of(hour, minute);
    }

    // ---- Ngay ----

    /**
     * Cho cua cum tu chi ngay: doan ngan nhat doc rieng ra cung ket qua, ma bo di thi cau het noi ngay. Nho dieu kien
     * sau, "gặp chị Mai ngày mai" chi mat chu "mai" cuoi.
     */
    private static int[] place(DateSpan days, String text, LocalDate today) {
        List<int[]> words = Pattern.compile("[^\\s" + MARK + "]+").matcher(text).results()
                .map(word -> new int[] {word.start(), word.end()}).toList();
        int tries = 0;
        for (int length = 1; length <= LONGEST_DATE && tries < MOST_TRIES; length++) {
            for (int first = 0; first + length <= words.size() && tries < MOST_TRIES; first++) {
                int from = words.get(first)[0];
                int to = words.get(first + length - 1)[1];
                if (QuestionReader.times(text.substring(from, to), today, false).equals(List.of(days))) {
                    tries++;
                    if (QuestionReader.times(without(text, from, to), today, false).isEmpty()) {
                        return new int[] {from, words.get(lastWord(words, first + length - 1, text))[1]};
                    }
                }
            }
        }
        throw new Unclear("Tôi không chắc cậu nói ngày nào. Cậu ghi ngày kiểu 29/12 giúp tôi.");
    }

    /** Keo cum tu ngan nhat toi het cac chu con thuoc ve ngay: "thứ Năm tuần" toi "sau", "29 tháng" toi "12". */
    private static int lastWord(List<int[]> words, int found, String text) {
        int last = found;
        while (last + 1 < words.size()
                && text.substring(words.get(last)[1], words.get(last + 1)[0]).isBlank()
                && continues(last == 0 ? "" : plain(text, words.get(last - 1)), plain(text, words.get(last)),
                        plain(text, words.get(last + 1)))) {
            last++;
        }
        return last;
    }

    private static String plain(String text, int[] word) {
        return stripMarks(text.substring(word[0], word[1])).replaceAll("[,.;:!?]+$", "");
    }

    /** Cung cac cach noi voi {@link QuestionReader}: "thứ Ba tới", "tháng sau", "tháng 12 năm 2026". */
    private static boolean continues(String before, String last, String next) {
        boolean weekday = before.equals("thu") || last.equals("nhat");
        return switch (next) {
            case "tuan" -> weekday;
            case "thang" -> isNumber(last);
            case "nam" -> isNumber(last) && before.equals("thang");
            case "nay", "sau", "toi", "truoc", "ke", "tiep", "theo" ->
                    weekday || Set.of("tuan", "thang", "nam", "ke", "tiep").contains(last);
            default -> isNumber(next) && !weekday && Set.of("thang", "nam").contains(last);
        };
    }

    private static boolean isNumber(String word) {
        return !word.isEmpty() && word.chars().allMatch(Character::isDigit);
    }

    /** Mot ngay, hoac nhieu ngay khi cau noi ro hai dau. "tuần sau", "cuối tuần" thi chua biet la ngay nao. */
    private static DateSpan days(DateSpan days, String said) {
        if (days.from().equals(days.to())) {
            return days;
        }
        Matcher word = RANGE_WORD.matcher(said);
        String plain = stripMarks(said);
        if (plain.startsWith("truoc ") || plain.startsWith("den ") || plain.startsWith("toi ")) {
            return DateSpan.of(days.to());
        }
        if (word.find() && word.start() > 0) {
            return days;
        }
        throw new Unclear("\"" + said + "\" là ngày nào? Cậu nhắn lại cả câu, ghi một ngày cụ thể giúp tôi.");
    }

    // ---- Phan con lai ----

    private static String without(String text, int from, int to) {
        return text.substring(0, from) + MARK + text.substring(to);
    }

    private static String rest(String text) {
        String before;
        String left = text;
        do {
            before = left;
            left = left.replaceAll(MARK + "[\\s,]*" + MARK, MARK);
            left = BEFORE_MARK.matcher(left).replaceAll(MARK);
            left = AFTER_MARK.matcher(left).replaceAll(MARK);
        } while (!left.equals(before));
        return left.replace(MARK, " ").replaceAll("\\s+", " ").replaceAll("^[\\s,.;:–-]+|[\\s,.;:–-]+$", "")
                .replaceAll(" ([,.;:])", "$1");
    }

    private static Pattern pattern(String words) {
        return Pattern.compile(wholeWords(words), flags());
    }

    private static int flags() {
        return Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    }
}
