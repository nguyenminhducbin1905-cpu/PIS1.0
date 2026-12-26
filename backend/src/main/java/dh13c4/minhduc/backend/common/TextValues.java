package dh13c4.minhduc.backend.common;

/** Chuan hoa o chu tuy chon truoc khi luu. */
public final class TextValues {

    private TextValues() {
    }

    /** Bo khoang trang hai dau; khong con chu nao thi null. */
    public static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
