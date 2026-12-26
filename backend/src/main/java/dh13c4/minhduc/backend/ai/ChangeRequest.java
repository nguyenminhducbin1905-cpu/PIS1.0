package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.ai.QuestionReader.wholeWords;
import static dh13c4.minhduc.backend.common.VietnameseText.stripMarks;

import dh13c4.minhduc.backend.ai.WhenReader.Found;
import dh13c4.minhduc.backend.ai.WhenReader.When;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.TemporalAmount;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Nhan ra cau nho ghi so (SRS TG9), lop thuan: "thêm lịch họp nhóm 15h thứ Ba, nhắc trước 30 phút, dặn mang laptop",
 * "dời họp nhóm sang 17h", "dặn họp nhóm: mang sạc". Luat co dinh, chay truoc khi hoi AI nen khong doi gi trong duong
 * hoi dap da do. Chi ra dieu chu muon; tim muc nao va ghi hay khong la viec cua {@link ChangeDrafts}.
 *
 * @param name ten muc moi (ADD), hoac chu de tim muc da co (MOVE, NOTE)
 * @param filter ngay gio dang co cua muc can tim, vi du "dời họp nhóm thứ Ba sang..."; rong khi cau khong noi
 * @param when ngay gio moi
 * @param reminder null khi cau khong noi gio nhac
 * @param note loi dan, nguyen van; null khi khong co
 * @param repeated cau noi "mỗi thứ Ba", "hàng tuần": chua ghi duoc lich lap lai nen phai noi ro
 * @param sure chac chan la nho ghi so. Khong chac ("đổi mật khẩu sang mai") ma khong thay muc nao thi de AI doc
 * @param unclear cau hoi lai khi ngay gio moi mo ho ma lai khong chac la nho ghi so ("chuyển họp nhóm sang tuần sau"):
 *     chi hoi khi co muc ten nhu vay; null khi moi thu da ro
 */
record ChangeRequest(
        Kind kind,
        Target target,
        String name,
        When filter,
        When when,
        Nudge reminder,
        String note,
        boolean repeated,
        boolean sure,
        String unclear) {

    enum Kind { ADD, MOVE, NOTE }

    enum Target { EVENT, TASK, ANY }

    /** Gio nhac: truoc bao lau, hoac dung luc nao. Dung mot trong hai. */
    record Nudge(TemporalAmount before, When at) {
    }

    /** Mot doan chu da tach gio nhac ra. */
    private record Cut(String text, Nudge reminder) {
    }

    /** Phan cau truoc loi dan, gio nhac da tach rieng. */
    private record Parts(String head, Nudge reminder, String note) {
    }

    static final int MAX_NAME = 255;
    static final int MAX_NOTE = 500;

    private static final When NO_TIME = new When(null, null, null, null, false);

    // ---- Cac nhom chu ----

    private static final String ME = "(?: (?:tôi|mình|tớ|tui|em))?";
    private static final String FOR_ME = "(?: (?:cho|giúp|hộ|giùm)" + ME + ")?";
    private static final String BOT = "(?:pis|quản gia|bạn|cậu)";
    private static final String TASK_NOUN = "công việc|đầu việc|việc|task";
    private static final String TASK_WORDS = TASK_NOUN + "|hạn chót|hạn|deadline";
    /** "cuộc họp nhóm": ten la "họp nhóm", chi bo chu "cuộc". */
    private static final String SESSION = "(?:cuộc|buổi)(?= (?:hẹn|họp|học|gặp))";
    private static final String EVENT_WORDS = "lịch hẹn|lịch trình|lịch|sự kiện|cuộc hẹn|buổi hẹn|" + SESSION;
    private static final String NOTE_WORDS = "lời dặn|dặn dò|dặn|ghi chú";
    private static final String NUMBERS = "một|hai|ba|bốn|năm|sáu|bảy|tám|chín|mười";
    private static final String MINUTES = "phút|ph|p|'";

    // ---- Dau cau, cuoi cau ----

    private static final Pattern POLITE_START = starting("(?:" + BOT + "(?: ơi)?|ơi|ê|này|hãy|làm ơn|(?:giúp|cho)" + ME
            + "|(?:(?:tôi|mình|tớ|tui) )?(?:muốn|cần|nhờ|có thể)(?: " + BOT + ")?)[, ]+");
    private static final Pattern POLITE_END = Pattern.compile("[\\s,]*" + wholeWords("(?:nhé|nha|nghe|ạ|với)(?: " + BOT
            + ")?|(?:giúp|hộ|giùm) (?:tôi|mình|tớ|tui|em)|(?:được|đc|dc) (?:không|ko|k)(?: " + BOT + ")?|" + BOT
            + " ơi") + "[\\s.!?]*$", flags());
    /** "Thêm lịch kiểu gì", "đổi lịch ở đâu" la cau hoi. */
    private static final Pattern QUESTION = Pattern.compile("(?:\\?|" + wholeWords(
            "(?:nhỉ|hả|gì|nào|đâu|ai|sao|không|chưa|mấy giờ|khi nào)(?: (?:nhỉ|vậy|ta|ấy|thế|rồi|ạ))*") + ")\\s*$",
            flags());

    // ---- Cac loai cau ----

    private static final Pattern ADD = starting("(?:thêm|tạo|đặt|ghi|lên)(?: (?:vào|thêm))?" + FOR_ME
            + "(?: (?:một|1|cái))? (?:(?<event>lịch trình|lịch|sự kiện|" + SESSION + ")|(?<task>" + TASK_NOUN + "))"
            + "(?: mới)?" + FOR_ME + "(?: là)?(?<rest>[\\s:,].*|)");
    private static final Pattern INTO_CALENDAR =
            starting("(?:thêm|ghi)" + FOR_ME + " (?<name>.+?) vào lịch(?<rest>.*)");
    private static final Pattern MOVE = starting("(?<verb>dời|rời|dịch|đổi|chuyển|sửa|hoãn|lùi|gia hạn)" + FOR_ME
            + "(?<kinds>(?: (?:giờ|ngày|của|" + EVENT_WORDS + "|" + TASK_WORDS + "))*) (?<rest>.+)");
    private static final Pattern MOVE_TO = words("sang|qua|tới|đến|thành|về|lại");
    /** "đổi lịch họp nhóm từ thứ Ba sang thứ Tư": chu "từ" chi noi ve lich cu. */
    private static final Pattern MOVE_FROM = words("từ(?= (?:\\d|thứ|chủ nhật|ngày|hôm|mùng|mồng|sáng|trưa|chiều|tối"
            + "|mai|t[2-7]|cn))");
    private static final Pattern NOTE = starting("(?:thêm )?(?:" + NOTE_WORDS + ")(?: (?:thêm|cho|vào|là))*"
            + "(?: (?:(?<event>" + EVENT_WORDS + ")|(?<task>" + TASK_NOUN + ")))?"
            + " (?<name>(?:[^:]|:(?=\\d))+?)\\s*:\\s*(?<note>.+)");
    private static final Pattern REPEATED = words("(?:mỗi|hàng|hằng) (?:ngày|tuần|tháng|năm|sáng|trưa|chiều|tối|thứ"
            + "|chủ nhật|t[2-7]|cn)");

    // ---- Nhung dieu chua lam duoc qua tin nhan: noi ro, khong de AI tra loi lac de ----

    private static final Pattern NOTE_WITHOUT_NAME = starting("(?:thêm )?(?:lời dặn|dặn dò|dặn)(?![\\w/]).*");
    private static final Pattern REMOVE = starting("(?:xóa|xoá|hủy|huỷ)" + FOR_ME + " (?:" + EVENT_WORDS + "|"
            + TASK_WORDS + ")(?![\\w/]).*");
    private static final Pattern FINISH =
            starting("(?:(?:đánh dấu|làm|đã) )*xong (?:" + TASK_NOUN + ")(?![\\w/]).+");
    private static final Pattern REMIND_ME = starting("nhắc(?: nhở)? (?:tôi|mình|tớ|tui|em)(?![\\w/]).+");

    // ---- Loi dan va gio nhac ----

    /** Chu cuoi cua mot ngay gio, de "15h mai dặn mang laptop" khong can dau phay. "Mai" viet hoa la ten nguoi. */
    private static final String AFTER_A_TIME = "(?<=" + inside("\\dh|h\\d\\d|:\\d\\d|\\d/\\d{1,2}|/\\d{4}|[\\d\\s](?:"
            + MINUTES + ")|giờ|tiếng|rưỡi|(?-i:mai)|mốt|kia|nay|này|tới|sau|sáng|trưa|chiều|tối|cả ngày|chủ nhật"
            + "|tháng \\d{1,2}|thứ [^\\s,]{1,4}|\\st[2-7]|\\scn") + ")\\s+(?:" + inside("và") + "\\s+)?";
    private static final Pattern NOTE_AT_END = Pattern.compile("(?:(?:[,.;\\n]\\s*(?:" + inside("và") + "\\s+)?|"
            + AFTER_A_TIME + ")" + wholeWords(NOTE_WORDS) + "(?:\\s*" + wholeWords("là|tôi|mình|thêm") + "|[\\s:])*"
            + "|\\s" + wholeWords(NOTE_WORDS) + "\\s*:\\s*)(?<note>.+)$", flags() | Pattern.DOTALL);
    /** "trước khi họp 30 phút", "trước đó 30 phút". */
    private static final String THE_START = "(?: (?:đó|hạn|(?:khi|giờ) (?:họp|học|hẹn|đi|thi|bắt đầu|diễn ra)))?";
    private static final String AMOUNT =
            "(?<amount>\\d{1,3}|nửa|" + NUMBERS + ")\\s?(?<unit>" + MINUTES + "|giờ|h|tiếng|ngày)";
    /** "1 giờ 30 phút", "1h30"; con "nhắc trước 1 tiếng 15h mai" thi 15 la gio cua lich. */
    private static final String EXTRA_MINUTES = "(?:(?<=h|giờ|tiếng)\\s?(?<extra>[0-5]?\\d)(?![\\d/:h]|\\s?giờ)"
            + "(?:\\s?(?:" + MINUTES + "))?)?";
    private static final Pattern REMIND_BEFORE = Pattern.compile("[\\s,.;]*" + wholeWords("(?:và )?nhắc" + ME + " trước"
            + THE_START + " " + AMOUNT + EXTRA_MINUTES + "(?<half> rưỡi)?"), flags());
    /** "nhắc 30 phút trước" la "nhắc trước 30 phút". */
    private static final Pattern REMIND_REVERSED =
            words("nhắc" + ME + " " + AMOUNT + "(?<half> rưỡi)? trước" + THE_START);
    private static final Pattern REMIND_AT = Pattern.compile("(?:[,.;]\\s*" + wholeWords("(?:và )?nhắc" + ME)
            + "|\\s" + wholeWords("(?:và )?nhắc" + ME + "(?: (?:lúc|vào)|(?= \\d{1,2}\\s?(?:h|giờ|:)))")
            + ")(?<at>[^,;]*)", flags());
    private static final Pattern SAME_DAY = words("cùng ngày|(?:ngày|hôm) (?:đó|ấy)");

    /**
     * Rong khi cau nay khong phai nho ghi so.
     *
     * @throws Unclear khi la nho ghi so nhung con thieu, mo ho, hoac chua lam duoc
     */
    static Optional<ChangeRequest> of(String message, LocalDate today) {
        String text = repeat(POLITE_START, message.strip());
        Matcher note = NOTE.matcher(text);
        if (note.matches()) {
            return Optional.of(note(note, today));
        }
        // Xem dau cau truoc khi doc gio nhac: "mai nhắc tôi việc gì" khong duoc thanh cau hoi lai.
        if (Stream.of(INTO_CALENDAR, ADD, MOVE).noneMatch(opening -> opening.matcher(text).matches())) {
            if (!QUESTION.matcher(text).find()) {
                refuseWhatIsNotDoneHere(text);
            }
            return Optional.empty();
        }
        Parts parts = parts(text, today);
        if (QUESTION.matcher(parts.head()).find()) {
            return Optional.empty();
        }
        Matcher into = INTO_CALENDAR.matcher(parts.head());
        if (into.matches()) {
            return Optional.of(add(Target.EVENT, into.group("name") + " " + into.group("rest"), parts, today));
        }
        Matcher add = ADD.matcher(parts.head());
        if (add.matches()) {
            Target target = add.group("event") != null ? Target.EVENT : Target.TASK;
            return Optional.of(add(target, add.group("rest"), parts, today));
        }
        Matcher move = MOVE.matcher(parts.head());
        return move.matches() ? move(move, parts, today) : Optional.empty();
    }

    private static void refuseWhatIsNotDoneHere(String text) {
        if (NOTE_WITHOUT_NAME.matcher(text).matches()) {
            throw new Unclear("Dặn cho mục nào thưa cậu? Cậu ghi tên, dấu hai chấm, rồi lời dặn. Ví dụ: dặn họp nhóm:"
                    + " mang sạc.");
        }
        if (REMOVE.matcher(text).matches()) {
            throw new Unclear("Xóa hay hủy thì tôi chưa làm qua tin nhắn được, vì lỡ nhầm sẽ khó lấy lại. Cậu làm trên"
                    + " web giúp tôi.");
        }
        if (FINISH.matcher(text).matches()) {
            throw new Unclear("Đánh dấu xong thì tôi chưa làm qua tin nhắn được, cậu bấm ở trang Hôm nay giúp tôi.");
        }
        if (REMIND_ME.matcher(text).matches()
                && (WhenReader.saysATime(text) || REMIND_BEFORE.matcher(text).find())) {
            throw new Unclear("Giờ nhắc phải đi kèm một việc hoặc một lịch, tôi chưa ghi gì. Cậu nhắn kiểu này giúp"
                    + " tôi: thêm việc gọi cho mẹ 10h mai, nhắc lúc 9h.");
        }
    }

    // ---- Tung loai ----

    private static ChangeRequest add(Target target, String rest, Parts parts, LocalDate today) {
        Found found = WhenReader.read(rest, today);
        if (found.rest().isBlank()) {
            throw new Unclear(target == Target.EVENT
                    ? "Cậu muốn thêm lịch gì? Ví dụ: thêm lịch họp nhóm 15h đến 16h30 thứ Ba."
                    : "Cậu muốn thêm việc gì? Ví dụ: thêm việc nộp báo cáo hạn 17h thứ Sáu.");
        }
        if (found.rest().length() > MAX_NAME) {
            throw new Unclear("Tên này dài quá " + MAX_NAME + " ký tự, cậu ghi ngắn lại giúp tôi.");
        }
        return new ChangeRequest(Kind.ADD, target, capitalized(found.rest()), NO_TIME, found.when(),
                parts.reminder(), parts.note(), REPEATED.matcher(rest).find(), true, null);
    }

    private static Optional<ChangeRequest> move(Matcher move, Parts parts, LocalDate today) {
        // "gia hạn" cung co chu "hạn", nen la viec.
        Target target = target(move.group("verb") + move.group("kinds"));
        boolean sure = target != Target.ANY || move.group("verb").equalsIgnoreCase("dời");
        String rest = move.group("rest");
        Unclear problem = null;
        String name = null;
        Matcher to = MOVE_TO.matcher(rest);
        while (to.find()) {
            String before = MOVE_FROM.matcher(rest.substring(0, to.start())).replaceAll("");
            try {
                Found moved = WhenReader.read(rest.substring(to.end()), today);
                if (!moved.when().isEmpty() && moved.rest().isEmpty()) {
                    Found old = WhenReader.read(before, today);
                    return Optional.of(moved(target, old.rest(), old.when(), moved.when(), parts, sure));
                }
            } catch (Unclear unclear) {
                if (problem == null) {
                    problem = unclear;
                    name = before;
                }
            }
        }
        if (problem == null) {
            try {
                Found all = WhenReader.read(rest, today);
                if (!all.when().isEmpty()) {
                    return Optional.of(moved(target, all.rest(), NO_TIME, all.when(), parts, sure));
                }
                problem = new Unclear("Cậu muốn dời sang lúc nào? Ví dụ: dời họp nhóm sang 17h thứ Tư.");
            } catch (Unclear unclear) {
                problem = unclear;
            }
        }
        if (sure) {
            throw problem;
        }
        return name == null ? Optional.empty() : doubtful(name, problem, today);
    }

    /** "Sửa lỗi xuất file, ngày bị đổi thành tháng trước" cung mo dau nhu nho doi lich: khong duoc hoi lai lac de. */
    private static Optional<ChangeRequest> doubtful(String said, Unclear unclear, LocalDate today) {
        try {
            Found old = WhenReader.read(said, today);
            return old.rest().isBlank()
                    ? Optional.empty()
                    : Optional.of(new ChangeRequest(Kind.MOVE, Target.ANY, old.rest(), old.when(), NO_TIME, null, null,
                            false, false, unclear.getMessage()));
        } catch (Unclear nameUnclearToo) {
            return Optional.empty();
        }
    }

    private static ChangeRequest moved(
            Target target, String name, When filter, When when, Parts parts, boolean sure) {
        requireName(name);
        return new ChangeRequest(
                Kind.MOVE, target, name, filter, when, parts.reminder(), parts.note(), false, sure, null);
    }

    private static ChangeRequest note(Matcher found, LocalDate today) {
        Cut note = cutReminderAtEnd(found.group("note").strip(), today);
        Found old = WhenReader.read(found.group("name"), today);
        requireName(old.rest());
        Target target = found.group("event") != null ? Target.EVENT
                : found.group("task") != null ? Target.TASK : Target.ANY;
        return new ChangeRequest(Kind.NOTE, target, old.rest(), old.when(), NO_TIME, note.reminder(),
                checked(note.text()), false, true, null);
    }

    private static void requireName(String name) {
        if (name.isBlank()) {
            throw new Unclear("Mục nào thưa cậu? Cậu ghi thêm tên, ví dụ: dời họp nhóm sang 17h.");
        }
    }

    private static Target target(String kinds) {
        if (words(TASK_WORDS).matcher(kinds).find()) {
            return Target.TASK;
        }
        return words("lịch|sự kiện|cuộc|buổi").matcher(kinds).find() ? Target.EVENT : Target.ANY;
    }

    // ---- Loi dan va gio nhac ----

    private static Parts parts(String text, LocalDate today) {
        String head = text;
        Cut note = new Cut(null, null);
        Matcher noted = NOTE_AT_END.matcher(text);
        if (noted.find()) {
            head = text.substring(0, noted.start());
            note = cutReminderAtEnd(noted.group("note").strip(), today);
        }
        Cut rest = cutReminder(repeat(POLITE_END, head), today);
        if (rest.reminder() != null && note.reminder() != null) {
            throw oneReminderOnly();
        }
        return new Parts(rest.text(), rest.reminder() != null ? rest.reminder() : note.reminder(),
                note.text() == null ? null : checked(note.text()));
    }

    /** Lay gio nhac ra khoi phan cau truoc loi dan. */
    private static Cut cutReminder(String text, LocalDate today) {
        String said = straight(text);
        Matcher before = REMIND_BEFORE.matcher(said);
        Matcher at = REMIND_AT.matcher(said);
        Nudge reminder;
        Matcher found;
        if (before.find()) {
            found = before;
            reminder = new Nudge(amount(before), null);
        } else if (at.find()) {
            found = at;
            reminder = new Nudge(null, moment(at.group("at"), today).orElseThrow(() -> new Unclear(
                    "Cậu muốn tôi nhắc lúc nào? Ví dụ: nhắc trước 30 phút, hoặc nhắc lúc 14h.")));
        } else {
            return new Cut(said, null);
        }
        String rest = (said.substring(0, found.start()) + " " + said.substring(found.end())).strip();
        if (REMIND_BEFORE.matcher(rest).find() || REMIND_AT.matcher(rest).find()) {
            throw oneReminderOnly();
        }
        return new Cut(rest, reminder);
    }

    /**
     * "dặn mang laptop, nhắc trước 30 phút": gio nhac noi sau cung thi khong phai loi dan. Con lai giu nguyen van, ke
     * ca khi giua loi dan co chu "nhắc".
     */
    private static Cut cutReminderAtEnd(String note, LocalDate today) {
        String said = straight(note);
        String polite = repeat(POLITE_END, said);
        Matcher before = REMIND_BEFORE.matcher(polite);
        while (before.find()) {
            if (before.start() > 0 && before.end() == polite.length()) {
                return new Cut(polite.substring(0, before.start()).strip(), new Nudge(amount(before), null));
            }
        }
        Matcher at = REMIND_AT.matcher(polite);
        while (at.find()) {
            Optional<When> moment = at.end() == polite.length() ? moment(at.group("at"), today) : Optional.empty();
            if (at.start() > 0 && moment.isPresent()) {
                return new Cut(polite.substring(0, at.start()).strip(), new Nudge(null, moment.get()));
            }
        }
        return new Cut(note, null);
    }

    private static String straight(String text) {
        return REMIND_REVERSED.matcher(text).replaceAll("nhắc trước ${amount} ${unit}${half}");
    }

    /** Dung mot gio, co the kem ngay; con chu nao khac thi khong phai gio nhac. */
    private static Optional<When> moment(String said, LocalDate today) {
        Found found = WhenReader.read(SAME_DAY.matcher(said).replaceAll(""), today);
        boolean clear = found.when().start() != null && found.when().end() == null && found.rest().isEmpty();
        return clear ? Optional.of(found.when()) : Optional.empty();
    }

    private static Unclear oneReminderOnly() {
        return new Unclear(
                "Mỗi câu tôi đặt được một giờ nhắc thôi. Cậu ghi một giờ, các giờ khác thêm trên web giúp tôi.");
    }

    private static TemporalAmount amount(Matcher found) {
        String said = stripMarks(found.group("amount"));
        String unit = stripMarks(found.group("unit"));
        boolean half = found.group("half") != null;
        if (unit.equals("ngay")) {
            if (said.equals("nua") || half) {
                throw new Unclear("Cậu muốn nhắc trước mấy giờ? Ví dụ: nhắc trước 12 giờ.");
            }
            return Period.ofDays(number(said));
        }
        int minutes = unit.startsWith("p") || unit.equals("'") ? 1 : 60;
        long total = said.equals("nua") ? minutes / 2 : (long) number(said) * minutes + (half ? minutes / 2 : 0);
        if (found.group("extra") != null) {
            total += Integer.parseInt(found.group("extra"));
        }
        if (total == 0) {
            throw new Unclear("Cậu muốn nhắc trước bao lâu? Ví dụ: nhắc trước 30 phút.");
        }
        return Duration.ofMinutes(total);
    }

    private static int number(String said) {
        return Character.isDigit(said.charAt(0))
                ? Integer.parseInt(said)
                : List.of(stripMarks(NUMBERS).split("\\|")).indexOf(said) + 1;
    }

    private static String checked(String note) {
        if (note.length() > MAX_NOTE) {
            throw new Unclear("Lời dặn dài quá " + MAX_NOTE + " ký tự, cậu ghi ngắn lại giúp tôi.");
        }
        return note;
    }

    // ---- Mau chu ----

    private static String repeat(Pattern pattern, String text) {
        String before;
        String left = text;
        do {
            before = left;
            left = pattern.matcher(left).replaceFirst("").strip();
        } while (!left.equals(before));
        return left;
    }

    private static String capitalized(String text) {
        return text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }

    /** Mau phai khop tu dau cau. */
    private static Pattern starting(String words) {
        return Pattern.compile("^" + inside(words), flags() | Pattern.DOTALL);
    }

    private static Pattern words(String words) {
        return Pattern.compile(wholeWords(words), flags());
    }

    /** Nhu {@link QuestionReader#wholeWords} nhung khong co hai hang rao, de ghep vao giua mot mau khac. */
    private static String inside(String words) {
        String whole = wholeWords(words);
        return whole.substring("(?<![\\w/])".length(), whole.length() - "(?![\\w/])".length());
    }

    private static int flags() {
        return Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    }
}
