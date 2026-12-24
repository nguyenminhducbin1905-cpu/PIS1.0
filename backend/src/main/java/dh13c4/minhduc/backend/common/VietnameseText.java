package dh13c4.minhduc.backend.common;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Noi duy nhat bo dau tieng Viet, de cau go khong dau van khop (cau xa giao SRS QG2, doc cau hoi SRS H3). */
public final class VietnameseText {

    private static final Pattern MARKS = Pattern.compile("\\p{M}");

    private VietnameseText() {
    }

    /** Chu thuong, khong dau: "Đến Hạn" thanh "den han". */
    public static String stripMarks(String text) {
        String lower = text.toLowerCase(Locale.ROOT).replace('đ', 'd');
        return MARKS.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD)).replaceAll("");
    }
}
