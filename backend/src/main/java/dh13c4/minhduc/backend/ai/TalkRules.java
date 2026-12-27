package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.common.VietnameseText;
import dh13c4.minhduc.backend.telegram.RecentTalk.Turn;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Luat cua phan tro chuyen (SRS QG6), lop thuan: tin nao khong duoc dua cho 4B, va loi nao cua 4B khong duoc toi tay
 * chu.
 *
 * <p>4B khong thay so luc tro chuyen, ma van hay noi nhu da xem: "chưa thấy việc nào quá hạn, cậu yên tâm". Tin vao mot
 * loi nhu vay thi chu lo viec, nen cau hoi ve so khong toi no, va loi no bi soat lai.
 */
final class TalkRules {

    /** Lich cua chu, khong phai "du lịch", "lịch sự", "lịch sử". */
    private static final String SCHEDULE = "(?<!du |thanh )lịch(?! (?:sử|sự|lãm|thiệp))";
    private static final String DEADLINE = "(?:quá|trễ|dời|đến|tới) hạn";

    /** Chu hoi thang ve lich, viec, han. "Không có gì làm" thi la than chan. */
    private static final Pattern ABOUT_THE_BOOK = pattern("việc (?:nào|gì(?! (?:để )?làm)|hôm nay|còn|đang)"
            + "|(?:mấy|bao nhiêu|những|các) việc|còn phải làm gì|(?:làm|lo) (?:cái )?gì trước"
            + "|(?:có|còn) (?:gì(?! (?:để )?làm)|việc(?! gì)|lịch|hẹn)\\b(?! (?:vui|hay|mới|đâu))"
            + "|quên (?:làm )?gì|trễ (?:gì|mấy|cái)|gấp nhất|ưu tiên (?:cái|gì)|dở (?:gì|cái)|xong (?:hết )?chưa"
            + "|(?:thế nào|tới đâu|đến đâu) rồi|điểm lại|tổng kết|thống kê|danh sách"
            + "|(?:tóm tắt|kế hoạch|báo cáo) (?:hôm|ngày|tuần|tháng)"
            + "|" + SCHEDULE + "|" + DEADLINE + "|hạn (?:nộp|nào|gì)|deadline|tiến độ|task");
    /** "Không", "chưa" chi la hoi khi dung cuoi: "làm mãi chưa xong" la than. */
    private static final Pattern QUESTION = pattern("gì|đâu|nào|mấy|nhiêu|sao|ai|bao giờ"
            + "|(?:không|k|ko|hông|chưa|hả|à|nhỉ)(?=(?: (?:ta|vậy|nhỉ|ạ|thế|đây|hả|nhé))?\\W*$)");
    private static final String DAY = "(?:(?:hôm )?nay|(?:ngày )?(?:mai|mốt)|(?:tuần|tháng)(?: này| sau| tới)?"
            + "|thứ (?:hai|ba|tư|năm|sáu|bảy|\\d)|chủ nhật)";
    /** Hoi ve mot ngay: "nay làm gì", "mai có bận không", hoac chi goi ten ngay do: "còn thứ sáu". */
    private static final Pattern QUESTION_ABOUT_A_DAY =
            pattern(DAY + "\\b.*\\b(?:gì|đâu|không|k|ko|chưa|nào|mấy|nhiêu|bận|rảnh)"
                    + "|^\\W*(?:(?:thế )?còn |xem )?" + DAY + "(?=\\W*$)");
    private static final Pattern REQUEST = pattern("giúp|hộ|giùm|dùm|làm ơn|nhé|nha|đi(?=\\W*$)"
            + "|nhắc|ghi|thêm|xóa|gọi|nhắn|gửi|viết|soạn|mở|bật|tắt|đặt|mua|tra|tìm|hẹn|đăng|tải");

    private static final Pattern TELLS_THE_BOOK =
            pattern("(?<!cửa |cuốn |quyển )sổ(?! (?:mũi|tay))|" + SCHEDULE + "|" + DEADLINE + "|việc nào");
    /** Loi nhac cua 4B chi co may cau vua noi, nen "tôi nhớ...", "tôi biết cậu..." la bia, co khi lay tu luot mau. */
    private static final Pattern CLAIMS_TO_KNOW =
            pattern("tôi(?: \\w+){0,2} (?:nhớ(?! rồi)|biết(?: rõ| là| rằng)? cậu)");
    private static final Pattern PROMISES = pattern("(?:tôi|pis)\\b(?:(?!\\bcậu\\b)[^.!?;])*?\\b(?:đã|sẽ|vừa)\\b"
            + "[^.!?;]*?\\b(?:ghi|lưu|nhắc|thêm|đặt|gọi|gửi|nhắn|bật|mở|xóa|hẹn|báo|tìm|giúp|sắp xếp|lo)"
            + "|để tôi (?:lo|ghi|nhớ|nhắc|giữ|làm|tìm|gọi)");

    private static final Pattern BETWEEN_SENTENCES = Pattern.compile("(?<=[.!?…])\\s+");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private TalkRules() {
    }

    static boolean withoutMarks(String message) {
        return message.codePoints().anyMatch(Character::isLetter)
                && VietnameseText.stripMarks(message).equals(message.toLowerCase(Locale.ROOT));
    }

    static boolean isAQuestion(String message) {
        return QUESTION.matcher(message).find();
    }

    static boolean asksAboutTheBook(String message) {
        return ABOUT_THE_BOOK.matcher(message).find();
    }

    /**
     * Phieu da chon viec, lich hay so lieu: chu that su can danh sach do, hay chi dang ke chuyen? Phieu hay dua loi
     * than toi do ("hôm nay tôi lười quá"). Dang tro chuyen thi chi cau hoi ve mot ngay moi chac la hoi so; chua tro
     * chuyen thi cau hoi nao cung la hoi so, va ca cau mot hai chu ("ngày mai").
     */
    static boolean asksForAList(String message, boolean talking) {
        return talking
                ? QUESTION_ABOUT_A_DAY.matcher(message).find()
                : isAQuestion(message) || length(message) <= 2;
    }

    /** Goi ten mot thu trong so chu khong hoi gi: "dự án PIS 2.0", "khóa luận". */
    static boolean namesSomething(String message) {
        return !isAQuestion(message) && length(message) <= 4;
    }

    private static int length(String message) {
        return message.strip().split("\\s+").length;
    }

    static boolean asksForSomethingToBeDone(String message) {
        return REQUEST.matcher(message).find();
    }

    /**
     * Loi dap khi chu dang tam su, sau khi bo cac cau hua hen, lac sang chu nuoc khac, hay co con so khong ai noi ra.
     *
     * @param turns may luot vua noi: 4B duoc nhac lai con so trong do, nhung khong lap lai loi cua chinh no
     * @param heard nhung gi khac 4B da nghe, tuc la cac con so no cung duoc nhac lai
     * @return "" khi khong con cau nao dung duoc
     */
    static String talk(String reply, List<Turn> turns, String heard) {
        Set<String> known = numbers(heard + turns);
        return checked(reply, turns, sentence -> known.containsAll(numbers(sentence)));
    }

    /** Cau tra loi mot cau hoi chung: duoc dung con so cua minh, con lai soat nhu {@link #talk}. */
    static String general(String reply, List<Turn> turns) {
        return checked(reply, turns, sentence -> true);
    }

    /** Ke chuyen trong so hay tu nhan la biet chu thi bo ca loi dap: cac cau con lai thuong noi tiep dieu bia do. */
    private static String checked(String reply, List<Turn> turns, Predicate<String> condition) {
        if (TELLS_THE_BOOK.matcher(reply).find() || CLAIMS_TO_KNOW.matcher(reply).find()) {
            return "";
        }
        List<String> usable = BETWEEN_SENTENCES.splitAsStream(reply.strip())
                .filter(TalkRules::inVietnamese)
                .filter(sentence -> !PROMISES.matcher(sentence).find())
                .filter(condition)
                .toList();
        List<String> fresh = usable.stream().filter(sentence -> !alreadySaid(sentence, turns)).toList();
        return String.join(" ", fresh.isEmpty() ? usable : fresh);
    }

    /** 4B hay chep lai cau no vua noi o luot truoc: ba phan tu so chu trung mot cau cu la chep. */
    private static boolean alreadySaid(String sentence, List<Turn> turns) {
        Set<String> words = words(sentence);
        return words.size() > 3 && turns.stream()
                .flatMap(turn -> BETWEEN_SENTENCES.splitAsStream(turn.pis()))
                .map(TalkRules::words)
                .anyMatch(before -> words.stream().filter(before::contains).count() * 4 >= words.size() * 3L);
    }

    private static Set<String> words(String sentence) {
        return Pattern.compile("[^\\p{L}\\d]+").splitAsStream(sentence.toLowerCase(Locale.ROOT))
                .filter(word -> !word.isEmpty())
                .collect(Collectors.toSet());
    }

    /** Qwen thinh thoang chen mot chu Han giua cau. */
    private static boolean inVietnamese(String sentence) {
        return sentence.codePoints().filter(Character::isLetter)
                .allMatch(letter -> Character.UnicodeScript.of(letter) == Character.UnicodeScript.LATIN);
    }

    private static Set<String> numbers(String text) {
        return NUMBER.matcher(text).results().map(MatchResult::group).collect(Collectors.toSet());
    }

    /** Tim nguyen tu, khong phan biet hoa thuong. */
    private static Pattern pattern(String words) {
        return Pattern.compile("\\b(?:" + words + ")\\b",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS);
    }
}
