package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.common.VietnameseText.stripMarks;
import static java.util.Map.entry;

import dh13c4.minhduc.backend.event.EventService;
import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Doc cau hoi truoc khi hoi 4B (SRS H1, H3), lop thuan: viet du chu viet tat, doc khoang thoi gian, cat cau hai y. 4B
 * hay sai phan thoi gian, con cach noi thoi gian la mot tap dong, nen luat co dinh doc chac hon.
 *
 * <p>Ban mau la experiment/reader.py, ban da dung de do o buoc 3. Hai ben phai cho cung ket qua tren bo bai
 * experiment/reader.json (QuestionReaderTest), nen khong sua rieng mot ben.
 */
final class QuestionReader {

    /** Khoang ngay, ca hai dau bao gom. */
    record DateSpan(LocalDate from, LocalDate to) {

        static DateSpan of(LocalDate day) {
            return new DateSpan(day, day);
        }

        boolean contains(LocalDate day) {
            return !day.isBefore(from) && !day.isAfter(to);
        }
    }

    /** Cach doi cum tu tim thay ra khoang ngay; null khi khong thanh ngay (vi du 31/2). */
    private interface Reading {
        DateSpan read(LocalDate today, boolean past, MatchResult found);
    }

    private record Rule(Pattern pattern, Reading reading) {
    }

    /** Mot cum tu chi thoi gian tim thay trong cau hoi. */
    private record Hit(Rule rule, MatchResult found) {
    }

    private static final Map<String, String> SHORT_FORMS = Map.ofEntries(
            entry("m", "mình"), entry("mk", "mình"), entry("k", "không"), entry("ko", "không"), entry("hk", "không"),
            entry("dc", "được"), entry("đc", "được"), entry("bn", "bao nhiêu"), entry("trc", "trước"),
            entry("nhg", "những"), entry("r", "rồi"), entry("h", "giờ"), entry("j", "gì"), entry("vs", "với"),
            entry("lm", "làm"), entry("cx", "cũng"), entry("hnay", "hôm nay"), entry("hqua", "hôm qua"),
            entry("clb", "câu lạc bộ"), entry("sdt", "số điện thoại"), entry("cn", "Chủ nhật"),
            entry("t2", "thứ Hai"), entry("t3", "thứ Ba"), entry("t4", "thứ Tư"), entry("t5", "thứ Năm"),
            entry("t6", "thứ Sáu"), entry("t7", "thứ Bảy"));

    private static final Pattern WORD = unicode("\\w+");
    /** 'rộng bao nhiêu m': met. O cho khac 'm' la 'mình'. */
    private static final Pattern METRES = unicode("(?iu)\\b(bao nhi[êe]u|bn|mấy) m\\b");

    private static final String NUMBERS = "một|hai|ba|bốn|năm|sáu|bảy|tám|chín|mười";
    private static final String WEEKDAYS = "hai|ba|tư|năm|sáu|bảy";
    private static final String THIS = "này|nay";
    private static final String BACK = "trước|rồi|vừa rồi|vừa qua|qua";
    private static final String AHEAD = "sau|tới|kế tiếp|tiếp theo";
    private static final String WHICH = THIS + "|" + BACK + "|" + AHEAD;
    private static final String AMOUNT = "(\\d{1,3}|" + NUMBERS + ")";
    private static final String PART = "(?:(?:đầu|giữa|cuối|trong|hết|cả) )?";
    private static final String DAY_NAME = "thứ (?:" + WEEKDAYS + "|[2-7])|chủ nhật";
    /** So dung truoc don vi thi khong phai ngay: 'mỗi ngày 30 phút'; con 'ngày 28 việc nào đến hạn' van la ngay 28. */
    private static final String NO_UNIT = "(?! (?:ngày|giờ|h|lần|buổi|bữa|tiếng|người|đứa|việc|task|trang|cuốn|quyển"
            + "|phút|km|nghìn|ngàn|triệu|tuổi)(?! (?:nào|gì))(?!\\w))";
    /** So khong kem chu "ngày", "thứ": cung khong phai gio 5:30, 5.30 hay 5%. */
    private static final String ALONE = "(?![:%]|[.]\\d)" + NO_UNIT;

    private static final List<String> NUMBER_WORDS = plainWords(NUMBERS);
    private static final List<String> WEEKDAY_WORDS = plainWords(WEEKDAYS);
    private static final List<String> BACK_WORDS = plainWords(BACK + "|ngoái");
    private static final List<String> AHEAD_WORDS = plainWords(AHEAD);

    /** Hai mau khop cung cho thi lay mau dai hon. */
    private static final List<Rule> RULES = List.of(
            rule(AMOUNT + " (ngày|tuần|tháng) (?:qua|vừa qua|vừa rồi|gần đây|nay)",
                    (today, past, found) -> rolling(today, found.group(1), found.group(2), false)),
            rule(AMOUNT + " (ngày|tuần|tháng) (?:tới|sắp tới|kế tiếp|tiếp theo)",
                    (today, past, found) -> rolling(today, found.group(1), found.group(2), true)),
            rule(AMOUNT + " (?:ngày|hôm) (trước|nữa)",
                    (today, past, found) -> DateSpan.of(today.plusDays(signed(found)))),
            rule(AMOUNT + " tuần (trước|nữa)", (today, past, found) -> week(today, signed(found))),
            rule(AMOUNT + " tháng (trước|nữa)", (today, past, found) -> month(today, signed(found))),
            rule("(?:ngày |mùng |mồng |hôm )?(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?", QuestionReader::dayAndMonth),
            rule("(?:ngày|mùng|mồng|hôm) (\\d{1,2})[.-](\\d{1,2})(?:[.-](\\d{4}))?", QuestionReader::dayAndMonth),
            rule("(?:ngày |mùng |mồng |hôm )?(\\d{1,2}) tháng (\\d{1,2})(?: năm (\\d{4}))?",
                    QuestionReader::dayAndMonth),
            rule("(?:ngày|mùng|mồng|hôm) (\\d{1,2})" + NO_UNIT,
                    (today, past, found) -> dayOnly(today, past, Integer.parseInt(found.group(1)))),
            rule("(?:ngày|mùng|mồng|hôm) (\\d{1,2}) tháng (" + WHICH + ")",
                    (today, past, found) -> dayOf(
                            month(today, step(found.group(2))), Integer.parseInt(found.group(1)))),
            rule("(" + DAY_NAME + ")(?: ((?:tuần )?(?:" + WHICH + ")))?",
                    (today, past, found) -> weekday(today, past, dayIndex(found.group(1)), found.group(2))),
            rule("cuối tuần(?: (" + WHICH + "))?", (today, past, found) -> weekend(today, step(found.group(1)))),
            rule(PART + "tuần (" + WHICH + ")", (today, past, found) -> week(today, step(found.group(1)))),
            rule("(?:trong|hết|cả) tuần", (today, past, found) -> week(today, 0)),
            // 'từ đầu tuần mình xong gì', 'từ đầu tuần tới thứ Sáu'; con 'từ đầu tuần tới mình có gì' la tuan sau.
            rule("từ đầu (tuần|năm)(?:(?! (?:" + WHICH + ")(?!\\w))"
                            + "|(?= tới (?:hết|cuối|giữa|ngày|thứ|chủ nhật|hôm|mai|tháng|\\d)))",
                    (today, past, found) -> stripMarks(found.group(1)).equals("tuan")
                            ? week(today, 0)
                            : wholeYear(today, "nay")),
            rule(PART + "tháng (" + WHICH + ")", (today, past, found) -> month(today, step(found.group(1)))),
            rule(PART + "tháng (\\d{1,2})(?:(?:/| năm )(\\d{4}))?",
                    (today, past, found) -> namedMonth(
                            today, past, Integer.parseInt(found.group(1)), found.group(2))),
            rule("(?:đầu|giữa|cuối|trong|hết|cả) tháng", (today, past, found) -> month(today, 0)),
            rule("năm (này|nay|trước|ngoái|sau|tới|\\d{4})|sang năm",
                    (today, past, found) -> wholeYear(today, found.group(1))),
            rule("(?:hôm|bữa) kia", (today, past, found) -> DateSpan.of(today.minusDays(2))),
            rule("(?:hôm|bữa|sáng|trưa|chiều|tối|đêm) qua", (today, past, found) -> DateSpan.of(today.minusDays(1))),
            rule("(?:ngày )?(?:hôm|bữa|sáng|trưa|chiều|tối|đêm) nay|từ (?:giờ|nay|bây giờ)(?= (?:đến|tới))",
                    (today, past, found) -> DateSpan.of(today)),
            rule("(?:ngày |sáng |trưa |chiều |tối |đêm )?mai(?! mốt)",
                    (today, past, found) -> DateSpan.of(today.plusDays(1))),
            rule("ngày (?:kia|mốt)", (today, past, found) -> DateSpan.of(today.plusDays(2))),
            new Rule(unicode("(?<!mai )\\bmốt\\b"), (today, past, found) -> DateSpan.of(today.plusDays(2))));

    /** Chu noi hai moc thanh mot khoang ('từ thứ Hai đến thứ Tư'), hoac ke lien nhau ('hôm nay và ngày mai'). */
    private static final String RANGE_WORDS = " (?:-|(?:cho )?(?:đến|den|tới|toi)(?: hết| het)?) ";
    private static final String JOIN_WORDS =
            "[ ,]*(?:và|va|với|voi|hay|hoặc|hoac|lẫn|lan)?(?: ?(?:cả|ca))?[ ,]*";
    private static final Pattern RANGE = unicode(RANGE_WORDS);
    private static final Pattern JOIN = unicode(JOIN_WORDS);
    /** 'trước thứ Sáu phải nộp gì': tu hom nay toi do. Khong nhan 'toi', vi thuong la 'tối thứ Sáu'. */
    private static final Pattern UNTIL = unicode("(?:^| )(?<!sắp )(?:đến|den|tới|trước|truoc)(?: hết| het)? $");
    private static final Pattern FROM = unicode("(?:^| )(?:từ|tu) $");
    private static final Pattern AFTER = unicode("(?:^| )sau $");
    private static final Pattern PART_OF_DAY = unicode("(?:sang|trua|chieu|toi|dem) ");
    /** 'từ đầu tháng tới giờ': 'tới' la den bay gio, khong phai 'tháng tới'. Tru 'từ tuần tới, giờ làm đổi...'. */
    private static final Pattern SINCE = unicode(wholeWords(
            "(?:từ (?!(?:tuần|tháng|năm) tới )|(?=đầu ))((?:[^\\s,.;?!]+ ){0,4}?[^\\s,.;?!]+)(?: cho)?"
                    + " (?:đến|tới) (?:giờ|nay|bây giờ|hiện tại|hôm nay)"));

    /** Mot moc trong chuoi: (chu "ngày ")(ten ngay)(tuan hay thang). 'thứ 2, 4, 6' la ba thu. */
    private static final String IN_WEEK =
            "()(" + DAY_NAME + "|[2-7]" + ALONE + ")( tuần (?:" + WHICH + "))?";
    private static final String IN_MONTH = "((?:ngày|mùng|mồng|hôm) )?(\\d{1,2})"
            + "(/\\d{1,2}(?:/\\d{4})?| tháng (?:\\d{1,2}(?: năm \\d{4})?|" + WHICH + ")|" + ALONE + ")";
    private static final Pattern ONE_IN_WEEK = anyCase(IN_WEEK);
    private static final Pattern ONE_IN_MONTH = anyCase(IN_MONTH);
    private static final Pattern WEEK_CHAIN = anyCase("(?=thứ|chủ)" + chain(IN_WEEK));
    private static final Pattern MONTH_CHAIN = anyCase(chain(IN_MONTH));
    private static final Pattern WEEK_FIRST = anyCase("(?:(\\d{1,3}|" + NUMBERS + "|đầu|giữa|cuối) )?"
            + "(tuần (?:" + WHICH + ")) (" + DAY_NAME + ")");
    /** '28-30/12'. */
    private static final Pattern DASH = unicode("(?<=\\d)-(?=\\d{1,2}(?:/\\d| tháng | thang ))");

    /** 'mỗi ngày 30 phút': khong phai ngay 30. */
    private static final Set<String> EACH = Set.of("moi", "mot", "hang");
    /** 'phòng 5', 'đề 6': so thu tu, khong phai ngay; dung cung ORDINALS. */
    private static final Set<String> NUMBERED = Set.of("so", "phong", "lop", "tang", "trang", "muc", "de");

    /** 'lần thứ hai', 'bạn thứ ba': thu tu, khong phai ngay trong tuan. */
    private static final Set<String> ORDINALS = Set.of(
            "lan", "ban", "bai", "chuong", "cau", "phan", "nguoi", "cai", "vong", "dot", "hang", "khoa", "nam", "mua",
            "buoi", "tuan", "dua", "con", "diem", "y");
    /** 'chị Mai', 'gặp Mai': ten nguoi. */
    private static final Set<String> BEFORE_A_NAME = Set.of(
            "chi", "co", "em", "ban", "anh", "bac", "di", "ba", "gap", "cung", "voi");

    /** Tu de hoi. 'gì đó', 'năm nào cũng', 'mấy hôm nay' khong phai dang hoi; 'không', 'chưa' chi la hoi o cuoi ve. */
    private static final Pattern ASKING = unicode(Stream.of(
                    "(?:gì|nào|ai|sao)(?! (?:đó|cũng))|đâu(?! (?:đó|cũng|tuần|tháng|năm|việc|tiên))"
                            + "|nhiêu|bao (?:lâu|giờ|xa)",
                    "mấy(?! (?:(?:hôm|bữa|ngày|tuần|tháng) (?:nay|này|trước|qua|vừa|gần)|ảnh|tính|giặt))",
                    "cho (?:\\w+ )?(?:xem|biết|hỏi|xin)|nhắc lại|liệt kê|check|tìm",
                    "(?:không|chưa)(?: (?:vậy|nhỉ|ta|ha|hả|nữa|hen|nhé|á|ạ|nè|trời))*[^\\w]*$")
            .map(QuestionReader::wholeWords)
            .collect(Collectors.joining("|")));
    private static final Pattern CUT = unicode("[?!;\\n]|\\.(?=\\s)|(?<!\\d),|,(?!\\d)|"
            + wholeWords("và|rồi|đồng thời|với lại|với cả") + "|(?=" + wholeWords("còn") + ")");

    /** Ve ngan hon chung nay chu ('lúc mấy giờ') la hoi them cua ve truoc. */
    private static final int SHORTEST_QUESTION = 4;

    private QuestionReader() {
    }

    // ---- Chu viet tat ----

    /** k thanh không, bn thanh bao nhiêu, t2 thanh thứ Hai... Chi doi ca mot tu, nen 22h va 50k giu nguyen. */
    static String expand(String question) {
        String text = METRES.matcher(Normalizer.normalize(question, Normalizer.Form.NFC)).replaceAll("$1 mét");
        return WORD.matcher(text)
                .replaceAll(word -> Matcher.quoteReplacement(
                        SHORT_FORMS.getOrDefault(word.group().toLowerCase(Locale.ROOT), word.group())));
    }

    // ---- Thoi gian ----

    /**
     * Cac khoang ngay trong cau hoi, theo thu tu xuat hien.
     *
     * @param past cau hoi ve viec da xong (STATS), nen "thứ Hai" la thu Hai vua qua
     */
    static List<DateSpan> times(String original, LocalDate today, boolean past) {
        String question = spellOut(Normalizer.normalize(original, Normalizer.Form.NFC).replaceAll("(?U)\\s+", " "));
        String text = question.toLowerCase(Locale.ROOT);
        List<DateSpan> spans = new ArrayList<>();
        Matcher since = SINCE.matcher(text);
        if (since.find()) {
            // 'đầu tuần nay', 'sáng nay', 'thứ hai nay': doc rieng moc dau, roi keo toi hom nay.
            List<DateSpan> first = times(since.group(1) + " nay", today, true);
            if (!first.isEmpty() && !first.getFirst().from().isAfter(today)) {
                spans.addAll(times(question.substring(0, since.start()), today, past));
                spans.add(new DateSpan(first.getFirst().from(), today));
                spans.addAll(times(question.substring(since.end()), today, past));
                return spans;
            }
        }
        int at = 0;
        int lastEnd = -1;
        while (true) {
            Hit hit = first(text, at);
            if (hit == null) {
                return spans;
            }
            hit = withoutUntil(text, hit);
            MatchResult found = hit.found();
            at = found.end();
            String between = text.substring(Math.max(lastEnd, 0), found.start());
            boolean joined = lastEnd >= 0 && JOIN.matcher(between).matches();
            DateSpan span = notATime(question, found, joined) ? null : hit.rule().reading().read(today, past, found);
            if (span == null) {
                continue;
            }
            if (lastEnd >= 0 && RANGE.matcher(between).matches()) {
                spans.add(range(spans.removeLast().from(), span.to()));
            } else if (joined) {
                spans.add(around(spans.removeLast(), span));
            } else {
                spans.add(oneSided(between, found.group(), span, today, past));
            }
            lastEnd = at;
        }
    }

    /** Cum tu chi thoi gian dung truoc nhat tu cho at, cung cho thi lay cum dai hon; null khi khong con. */
    private static Hit first(String text, int at) {
        Hit first = null;
        for (Rule rule : RULES) {
            Matcher matcher = rule.pattern().matcher(text);
            if (matcher.find(at) && (first == null || matcher.start() < first.found().start()
                    || matcher.start() == first.found().start() && matcher.end() > first.found().end())) {
                first = new Hit(rule, matcher.toMatchResult());
            }
        }
        return first;
    }

    /** 'thứ Hai tới thứ Sáu': sau 'tới' con mot moc nua thi 'tới' la den, khong phai "thứ Hai tới". */
    private static Hit withoutUntil(String text, Hit hit) {
        String said = hit.found().group();
        int end = hit.found().end();
        if (!stripMarks(said).endsWith(" toi") || end == text.length()) {
            return hit;
        }
        Hit following = first(text, end + 1);
        if (following == null || following.found().start() != end + 1) {
            return hit;
        }
        Hit shorter = first(text.substring(0, end - " tới".length()), hit.found().start());
        boolean same = shorter != null && said.length() == shorter.found().group().length() + " tới".length();
        return same ? shorter : hit;
    }

    /** Viet du nhung gi nguoi hoi noi chung cho ca chuoi, de tung moc doc rieng duoc. */
    private static String spellOut(String question) {
        String text = rewrite(DASH.matcher(question).replaceAll(" - "), WEEK_FIRST, QuestionReader::weekBehind);
        String weeks = rewrite(text, WEEK_CHAIN, said -> share(text, said, ONE_IN_WEEK, false));
        return rewrite(weeks, MONTH_CHAIN, said -> share(weeks, said, ONE_IN_MONTH, true));
    }

    private static String rewrite(String text, Pattern pattern, Function<MatchResult, String> inFull) {
        return pattern.matcher(text).replaceAll(said -> Matcher.quoteReplacement(inFull.apply(said)));
    }

    /** 'tuần sau thứ Sáu' la 'thứ Sáu tuần sau'. Tru 'cuối tuần tới thứ Ba' ('tới' la den), '2 tuần trước thứ Sáu'. */
    private static String weekBehind(MatchResult said) {
        boolean kept = said.group(1) != null
                && (!Set.of("dau", "giua", "cuoi").contains(stripMarks(said.group(1)))
                        || stripMarks(said.group(2)).endsWith(" toi"));
        return kept ? said.group() : said.group(3) + " " + said.group(2);
    }

    /**
     * Ghi du cho tung moc phan chi noi mot lan: 'thứ Bảy, Chủ nhật tuần sau', 'thứ 2, 4, 6', 'từ 20 đến 25/12'. Tuan,
     * thang chi dung chung khi hai moc dung thu tu: 'từ thứ Năm đến thứ Ba tuần sau' la tu thu Nam tuan nay.
     *
     * @param dated chuoi ngay co so, khong phai chuoi thu trong tuan
     */
    private static String share(String question, MatchResult said, Pattern one, boolean dated) {
        List<MatchResult> found = one.matcher(said.group()).results().toList();
        int[] places = found.stream()
                .mapToInt(day -> dated ? Integer.parseInt(day.group(2)) : dayIndex(day.group(2)))
                .toArray();
        String[] marks = found.stream().map(day -> orEmpty(day.group(3))).toArray(String[]::new);
        for (int i = found.size() - 2; i >= 0; i--) {
            if (marks[i].isEmpty() && places[i] < places[i + 1]) {
                marks[i] = marks[i + 1];
            }
        }
        for (int i = 1; i < found.size(); i++) {
            if (marks[i].isEmpty() && places[i] > places[i - 1]) {
                marks[i] = marks[i - 1];
            }
        }
        boolean rising = IntStream.range(0, found.size())
                .filter(i -> bare(found.get(i)))
                .allMatch(i -> i > 0 && places[i] > places[i - 1]);
        List<String> words = plainTokens(question.substring(0, said.start()));
        String before = words.isEmpty() ? "" : words.getLast();
        String months = String.join("", marks);
        boolean dates = dated && (!orEmpty(found.getFirst().group(1)).isEmpty() && !months.isEmpty()
                || months.chars().anyMatch(Character::isDigit)
                        && !ORDINALS.contains(before) && !NUMBERED.contains(before));
        if (EACH.contains(before) || !rising && !dates) {
            // 'mỗi ngày 2, 3 bài', 'thứ 7 3 rưỡi', 'bài 5, 6/12 nộp', '2, 3 tháng trước'.
            return said.group();
        }
        StringBuilder full = new StringBuilder();
        int end = 0;
        for (int i = 0; i < found.size(); i++) {
            MatchResult day = found.get(i);
            full.append(said.group(), end, day.start())
                    .append(bare(day) ? dated ? "ngày " : "thứ " : orEmpty(day.group(1)))
                    .append(day.group(2))
                    .append(marks[i]);
            end = day.end();
        }
        return full.append(said.group().substring(end)).toString();
    }

    /** So khong co chu "ngày", "thứ" dung truoc. */
    private static boolean bare(MatchResult day) {
        return orEmpty(day.group(1)).isEmpty() && isNumber(day.group(2));
    }

    private static String orEmpty(String words) {
        return words == null ? "" : words;
    }

    /**
     * Khoang chi noi mot dau: 'trước thứ Sáu', 'sau thứ Sáu', 'từ thứ Hai'. Noi moc dau thi xem toi nay neu moc do da
     * qua, con lai xem tiep nhu agenda khi thieu ngay cuoi (SRS E6).
     */
    private static DateSpan oneSided(String before, String said, DateSpan span, LocalDate today, boolean past) {
        if (UNTIL.matcher(before).find() && span.to().isAfter(today)) {
            return new DateSpan(today, span.to());
        }
        boolean after = AFTER.matcher(before).find();
        String plain = stripMarks(said);
        if (!after && !FROM.matcher(before).find() && !plain.startsWith("tu ")) {
            return span;
        }
        LocalDate first = after ? span.to().plusDays(1) : span.from();
        if (!first.isAfter(today) && (past || span.to().isBefore(today))) {
            return new DateSpan(first, today);
        }
        // 'từ sáng mai' thuong chi la ngay mai.
        if (!first.isBefore(today) && (after || !PART_OF_DAY.matcher(plain).lookingAt())) {
            LocalDate last = first.plusDays(EventService.DEFAULT_AGENDA_EXTRA_DAYS);
            return new DateSpan(first, last.isAfter(span.to()) ? last : span.to());
        }
        return span;
    }

    /** Tu "thứ Sáu đến thứ Hai": moc sau dung truoc moc dau thi lay lan toi cua no. */
    private static DateSpan range(LocalDate from, LocalDate to) {
        LocalDate last = to;
        while (last.isBefore(from)) {
            last = last.plusDays(7);
        }
        return new DateSpan(from, last);
    }

    private static DateSpan around(DateSpan a, DateSpan b) {
        return new DateSpan(
                a.from().isBefore(b.from()) ? a.from() : b.from(), a.to().isAfter(b.to()) ? a.to() : b.to());
    }

    /** 'bản nháp thứ hai', 'chị Mai', 'mỗi ngày 30 phút', 'từ trước tới nay', 'mấy hôm nay' khong phai khoang ngay. */
    private static boolean notATime(String question, MatchResult found, boolean joined) {
        List<String> words = plainTokens(question.substring(0, found.start()));
        String said = stripMarks(found.group());
        String before = words.isEmpty() ? "" : words.getLast();
        if (said.startsWith("thu ")) {
            return ORDINALS.contains(before) || words.size() > 1 && words.get(words.size() - 2).equals("ban");
        }
        if (said.equals("mai")) {
            if (!words.isEmpty() && Character.isUpperCase(question.codePointAt(found.start()))) {
                return true;
            }
            // 'hôm nay với mai', 'Với mai thì sao' la ngay mai; 'hẹn với mai' la ten nguoi.
            boolean alsoTomorrow = before.equals("voi") && (joined || words.size() == 1);
            return !alsoTomorrow && BEFORE_A_NAME.contains(before);
        }
        if (said.equals("toi nay") && Set.of("truoc", "xua", "do", "dau").contains(before)) {
            return true;
        }
        if (said.endsWith(" nay") && before.equals("may")) {
            return true;
        }
        return said.startsWith("ngay ") && isNumber(said.substring(5)) && EACH.contains(before);
    }

    // ---- Tung cach noi ----

    /** -1, 0 hoac 1 cho "trước", "này", "sau" va cac cach noi cung nghia; words co the rong. */
    private static int step(String words) {
        String plain = words == null ? "" : stripMarks(words);
        return BACK_WORDS.contains(plain) ? -1 : AHEAD_WORDS.contains(plain) ? 1 : 0;
    }

    private static int number(String words) {
        return isNumber(words) ? Integer.parseInt(words) : NUMBER_WORDS.indexOf(stripMarks(words)) + 1;
    }

    /** "2 hôm trước" la -2, "2 hôm nữa" la 2. */
    private static int signed(MatchResult found) {
        return number(found.group(1)) * (stripMarks(found.group(2)).equals("nua") ? 1 : -1);
    }

    /** N ngay qua gom ca hom nay (S1, T7); N ngay toi bat dau tu mai (T5). */
    private static DateSpan rolling(LocalDate today, String amount, String unit, boolean ahead) {
        int days = number(amount) * switch (stripMarks(unit)) {
            case "ngay" -> 1;
            case "tuan" -> 7;
            default -> 30;
        };
        return ahead
                ? new DateSpan(today.plusDays(1), today.plusDays(days))
                : new DateSpan(today.minusDays(days - 1L), today);
    }

    private static DateSpan week(LocalDate today, int step) {
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1L).plusWeeks(step);
        return new DateSpan(monday, monday.plusDays(6));
    }

    private static DateSpan weekend(LocalDate today, int step) {
        LocalDate monday = week(today, step).from();
        return new DateSpan(monday.plusDays(5), monday.plusDays(6));
    }

    private static DateSpan month(LocalDate today, int step) {
        return wholeMonth(YearMonth.from(today).plusMonths(step));
    }

    private static DateSpan wholeMonth(YearMonth month) {
        return new DateSpan(month.atDay(1), month.atEndOfMonth());
    }

    /** "tháng 5": thang 5 gan hom nay nhat; hoi ve viec da xong thi la thang 5 vua qua. */
    private static DateSpan namedMonth(LocalDate today, boolean past, int number, String year) {
        if (number < 1 || number > 12) {
            return null;
        }
        return years(today, year)
                .mapToObj(y -> wholeMonth(YearMonth.of(y, number)))
                .filter(span -> year != null || !past || !span.from().isAfter(today))
                .min(Comparator.comparingLong(span -> distance(span.from(), today)))
                .orElseThrow();
    }

    /** which rong la "sang năm". */
    private static DateSpan wholeYear(LocalDate today, String which) {
        int year = which == null
                ? today.getYear() + 1
                : isNumber(which) ? Integer.parseInt(which) : today.getYear() + step(which);
        return new DateSpan(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    /** "22/12", "22 tháng 12 năm 2026"; thieu nam thi lay nam gan nhat, hoi ve viec da xong thi lan vua qua. */
    private static DateSpan dayAndMonth(LocalDate today, boolean past, MatchResult found) {
        int day = Integer.parseInt(found.group(1));
        int month = Integer.parseInt(found.group(2));
        boolean anyYear = found.group(3) != null || !past;
        return nearest(today, years(today, found.group(3))
                .mapToObj(year -> date(year, month, day))
                .filter(date -> date == null || anyYear || !date.isAfter(today)));
    }

    /** "ngày 5 tháng sau"; null khi thang do khong co ngay do. */
    private static DateSpan dayOf(DateSpan month, int day) {
        LocalDate found = date(month.from().getYear(), month.from().getMonthValue(), day);
        return found == null ? null : DateSpan.of(found);
    }

    /** "ngày 28": lan toi gan nhat, hoac lan vua qua khi hoi ve viec da xong. */
    private static DateSpan dayOnly(LocalDate today, boolean past, int day) {
        return nearest(today, IntStream.rangeClosed(-2, 2)
                .mapToObj(step -> YearMonth.from(today).plusMonths(step))
                .map(month -> date(month.getYear(), month.getMonthValue(), day))
                .filter(date -> date == null || (past ? !date.isAfter(today) : !date.isBefore(today))));
    }

    private static DateSpan nearest(LocalDate today, Stream<LocalDate> days) {
        return days.filter(day -> day != null)
                .min(Comparator.comparingLong(day -> distance(day, today)))
                .map(DateSpan::of)
                .orElse(null);
    }

    /** index: 0 la thu Hai, 6 la Chu nhat. which: "này", "sau", "tuần trước"... hoac rong. */
    private static DateSpan weekday(LocalDate today, boolean past, int index, String which) {
        String plain = which == null ? "" : stripMarks(which);
        int now = today.getDayOfWeek().getValue() - 1;
        LocalDate day;
        if (plain.startsWith("tuan ")) {
            day = week(today, step(plain.substring(5))).from().plusDays(index);
        } else if (plain.equals("sau")) {
            day = week(today, 1).from().plusDays(index);
        } else if (step(plain) > 0) {
            day = today.plusDays(Math.floorMod(index - now - 1, 7) + 1L);
        } else if (step(plain) < 0) {
            day = today.minusDays(Math.floorMod(now - index - 1, 7) + 1L);
        } else {
            day = past ? today.minusDays(Math.floorMod(now - index, 7)) : today.plusDays(Math.floorMod(index - now, 7));
        }
        return DateSpan.of(day);
    }

    /** 'thứ Hai', 'thứ 2' la 0, 'Chủ nhật' la 6. */
    private static int dayIndex(String name) {
        String last = plainTokens(name).getLast();
        return last.equals("nhat") ? 6 : isNumber(last) ? Integer.parseInt(last) - 2 : WEEKDAY_WORDS.indexOf(last);
    }

    private static IntStream years(LocalDate today, String year) {
        return year != null
                ? IntStream.of(Integer.parseInt(year))
                : IntStream.rangeClosed(today.getYear() - 1, today.getYear() + 1);
    }

    /** null khi khong co ngay do (31/2, 5/13). */
    private static LocalDate date(int year, int month, int day) {
        try {
            return LocalDate.of(year, month, day);
        } catch (DateTimeException noSuchDay) {
            return null;
        }
    }

    private static long distance(LocalDate day, LocalDate today) {
        return Math.abs(ChronoUnit.DAYS.between(day, today));
    }

    // ---- Cau hai y ----

    /**
     * Cac y duoc hoi trong cau, theo thu tu; mot y thi tra nguyen cau. "Mai có lịch gì, cô Thảo dặn gì" la hai y. Ve
     * khong hoi gi ("dạo này lười quá") di voi ve sau, dung cuoi cau thi di voi ve truoc.
     */
    static List<String> parts(String original) {
        String question = Normalizer.normalize(original, Normalizer.Form.NFC);
        String text = question.toLowerCase(Locale.ROOT);
        List<int[]> asked = new ArrayList<>();
        int start = 0;
        int waiting = -1;
        Matcher cut = CUT.matcher(text);
        boolean more = true;
        while (more) {
            more = cut.find();
            int end = more ? cut.start() : text.length();
            String piece = text.substring(start, end);
            if (!piece.isBlank()) {
                int begin = waiting < 0 ? start : waiting;
                waiting = -1;
                if (!ASKING.matcher(piece).find()) {
                    waiting = begin;
                } else if (!asked.isEmpty() && piece.strip().split("(?U)\\s+").length < SHORTEST_QUESTION) {
                    asked.getLast()[1] = end;
                } else {
                    asked.add(new int[] {begin, end});
                }
            }
            start = more ? cut.end() : end;
        }
        if (waiting >= 0 && !asked.isEmpty()) {
            asked.getLast()[1] = text.length();
        }
        return asked.size() > 1
                ? asked.stream().map(part -> trim(question.substring(part[0], part[1]))).toList()
                : List.of(question);
    }

    /** Bo dau cach, dau phay, dau cham o hai dau. */
    private static String trim(String part) {
        return part.replaceAll("^[ ,.]+|[ ,.]+$", "");
    }

    // ---- Mau chu ----

    private static Rule rule(String words, Reading reading) {
        return new Rule(unicode(wholeWords(words)), reading);
    }

    /**
     * Chu co dau trong mau khop ca ban khong dau, nhung khong khop dau khac: "thứ tư" khop "thu tu", khong khop
     * "thứ tự".
     */
    static String wholeWords(String words) {
        StringBuilder pattern = new StringBuilder();
        for (char c : words.toCharArray()) {
            String plain = stripMarks(String.valueOf(c));
            if (Character.isLetter(c) && !plain.equals(String.valueOf(c))) {
                pattern.append('[').append(c).append(plain).append(']');
            } else {
                pattern.append(c);
            }
        }
        return "(?<![\\w/])(?:" + pattern + ")(?![\\w/])";
    }

    /** Hai moc cung kieu tro len, noi nhau bang "đến", "và", dau phay hoac dau cach. */
    private static String chain(String one) {
        return one + "(?:(?:" + RANGE_WORDS + "|(?=[ ,])" + JOIN_WORDS + ")" + one + ")+";
    }

    /** Nhu {@link #rule}, nhung khop ca chu hoa: dung truoc khi doi cau hoi ra chu thuong. */
    private static Pattern anyCase(String words) {
        return unicode("(?iu)" + wholeWords(words));
    }

    /** \w, \b, \s theo Unicode, de chu tieng Viet co dau cung la chu. */
    private static Pattern unicode(String pattern) {
        return Pattern.compile(pattern, Pattern.UNICODE_CHARACTER_CLASS);
    }

    private static List<String> plainWords(String choices) {
        return Stream.of(choices.split("\\|")).map(word -> stripMarks(word)).toList();
    }

    private static List<String> plainTokens(String text) {
        return Stream.of(stripMarks(text).split("(?U)\\s+")).filter(word -> !word.isEmpty()).toList();
    }

    private static boolean isNumber(String text) {
        return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
    }
}
