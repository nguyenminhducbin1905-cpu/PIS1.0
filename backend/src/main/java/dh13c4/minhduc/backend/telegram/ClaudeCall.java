package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.common.VietnameseText;
import java.text.Normalizer;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chu goi ten Claude trong mot tin (SRS TG10), lop thuan: "hỏi Claude: chia việc tuần này" hay "Claude ơi". Noi ve
 * Claude ("Claude là ai") thi khong phai la goi. Goi cung chi mo ban xem truoc, khong tu gui gi.
 */
final class ClaudeCall {

    private static final String HELLO = "(?:chao|alo|hey|e|nay)";
    /** Phan goi o dau tin. Cac mau o day viet khong dau, va dau xuong dong da thanh dau cach. */
    private static final Pattern CALL = Pattern.compile("^(?:pis(?: +oi)?[, ]+)?"
            + "(?:(?:hoi|nho|goi)(?: +(?:thang|bot|ban|anh|con))? +claude(?: +(?:giup|ho|gium)(?: +(?:toi|minh|to))?)?"
            + "(?: *[:,.] *| +|$)"
            + "|(?:" + HELLO + " +)?claude +oi(?: *[:,.!] *| +|$)"
            + "|claude *(?:[:,] *|[!?.]*$)"
            + "|" + HELLO + " +claude[!?.]*$)");
    /** Sau loi goi chi con may chu nay thi chua hoi gi. */
    private static final Pattern NO_QUESTION = Pattern.compile(
            "(?:(?:di|nhe|nha|a|voi|giup|toi|minh|dau|roi|co|o|day|do|khong|ko|k|nghe|duoc|dc|ai)[ ,.!?]*)*");
    private static final Pattern WHERE = Pattern.compile(
            "claude +(?:dau(?: +roi)?|co +(?:o +)?(?:day|do) +(?:khong|ko|k))[?!. ]*");

    private ClaudeCall() {
    }

    /** Cau hoi danh cho Claude, nguyen van ca xuong dong; "" khi chi goi ten. Optional rong khi khong goi. */
    static Optional<String> of(String text) {
        if (text == null) {
            return Optional.empty();
        }
        // Dang dung san (NFC): moi chu cai co dau la mot ky tu, nen vi tri tren ban khong dau dung voi ban goc.
        String said = Normalizer.normalize(text, Normalizer.Form.NFC).strip();
        String plain = VietnameseText.stripMarks(said).replaceAll("\\s", " ");
        if (plain.length() != said.length()) {
            return Optional.empty();
        }
        if (WHERE.matcher(plain).matches()) {
            return Optional.of("");
        }
        Matcher call = CALL.matcher(plain);
        if (!call.find()) {
            return Optional.empty();
        }
        boolean nameOnly = NO_QUESTION.matcher(plain.substring(call.end())).matches();
        return Optional.of(nameOnly ? "" : said.substring(call.end()));
    }
}
