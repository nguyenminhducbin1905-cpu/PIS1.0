package dh13c4.minhduc.backend.ai;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Nhan ra cau nho tro ly nho mot dieu (SRS H12), lop thuan: "nhớ giúp tôi là cô Hạnh nhận bài qua email". Luat co dinh,
 * khong hoi AI. Chi ra ban nhap: chu xem lai roi bam Luu thi moi thanh Memory (BR-25).
 */
final class RememberRequest {

    private static final int FLAGS =
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
    private static final String FOR_ME = "(?:giúp|hộ|giùm|dùm|cho)(?: (?:tôi|mình|tớ|tui|tao|t))?";
    /** Loi nho o dau cau. "Nhớ" dung mot minh thi khong tinh, vi "nhớ mẹ quá" khong phai la nho ghi lai. */
    private static final Pattern OPENING = Pattern.compile(
            "^(?:" + QuestionReader.wholeWords("(?:hãy|bạn|làm ơn|nhờ bạn)") + ",? )*"
                    + QuestionReader.wholeWords("(?:(?:ghi nhớ|ghi lại|lưu lại|nhớ lấy)(?: " + FOR_ME + ")?"
                            + "|(?:nhớ|lưu) " + FOR_ME
                            + "|nhớ(?= (?:là|rằng) ))"
                            + "(?: (?:điều|chuyện|việc|cái) này)?(?: (?:là|rằng|nhé|nha))?")
                    + "[\\s:,.-]*",
            FLAGS);
    /** "Nhớ là cô dặn gì nhỉ" la cau hoi, khong phai dieu can nho. */
    private static final Pattern QUESTION = Pattern.compile(
            "(?:\\?|" + QuestionReader.wholeWords("(?:nhỉ|hả|gì|nào|đâu|ai|sao|không|chưa)(?: (?:nhỉ|vậy|ta|ấy))*")
                    + ")$",
            FLAGS);

    private RememberRequest() {
    }

    /** Dieu can nho, viet hoa chu dau; rong khi cau nay khong phai loi nho. */
    static Optional<String> of(String message) {
        String text = message.strip();
        Matcher opening = OPENING.matcher(text);
        if (!opening.find() || opening.end() == text.length() || QUESTION.matcher(text).find()) {
            return Optional.empty();
        }
        String content = text.substring(opening.end());
        return Optional.of(content.substring(0, 1).toUpperCase(Locale.ROOT) + content.substring(1));
    }
}
