package dh13c4.minhduc.backend.telegram;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tin co phan gap (SRS TG8): chu doc dung tung chu se gui, ke ca khi du lieu co dau cua HTML. */
class FoldedTextTest {

    private static final FoldedText TEXT = new FoldedText(
            List.of("Bản xem trước", "Câu hỏi: a < b & c?"),
            "Xem bản gửi", "Hôm nay: 26/12\n\n- [ ] Viết <b>Chương 3</b>\n    - [x] Đề cương", List.of("Tốn 0,1 USD"));

    @Test
    void theHtmlShowsEveryCharacterAsWritten() {
        assertThat(TEXT.html("[dev] ")).isEqualTo("<p><b>[dev] Bản xem trước</b></p>"
                + "<p>Câu hỏi: a &lt; b &amp; c?</p>"
                + "<details><summary>Xem bản gửi</summary>"
                + "<p>Hôm nay: 26/12</p>"
                + "<p>- [ ] Viết &lt;b&gt;Chương 3&lt;/b&gt;</p>"
                + "<p>&nbsp;&nbsp;&nbsp;&nbsp;- [x] Đề cương</p>"
                + "</details>"
                + "<p>Tốn 0,1 USD</p>");
    }

    @Test
    void thePlainVersionHoldsTheSameWords() {
        assertThat(TEXT.plain()).isEqualTo("""
                Bản xem trước
                Câu hỏi: a < b & c?

                Xem bản gửi:
                Hôm nay: 26/12

                - [ ] Viết <b>Chương 3</b>
                    - [x] Đề cương

                Tốn 0,1 USD""");
    }

    @Test
    void oneLineHasNoFoldedPart() {
        FoldedText line = FoldedText.line("Đã hủy.");

        assertThat(line.html("")).isEqualTo("<p><b>Đã hủy.</b></p>");
        assertThat(line.plain()).isEqualTo("Đã hủy.");
    }
}
