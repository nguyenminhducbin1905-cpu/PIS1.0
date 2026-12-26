package dh13c4.minhduc.backend.telegram;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Nhan ra chu goi Claude (SRS TG10): goi thi giu nguyen van cau hoi, noi ve Claude thi khong phai la goi. */
class ClaudeCallTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            hỏi Claude: Chia việc tuần này sao cho kịp | Chia việc tuần này sao cho kịp
            hoi claude chia viec tuan nay | chia viec tuan nay
            nhờ thằng Claude giúp tôi: viết mở bài | viết mở bài
            Claude ơi, xếp lại các việc giúp tôi | xếp lại các việc giúp tôi
            claude: mai nên làm gì trước? | mai nên làm gì trước?
            PIS ơi, hỏi Claude: Đề cương nên có mấy chương | Đề cương nên có mấy chương
            """)
    void theQuestionIsKeptWordForWord(String message, String question) {
        assertThat(ClaudeCall.of(message)).contains(question);
    }

    /** Cau hoi cho Claude hay dai va co nhieu dong. */
    @Test
    void theLinesOfTheQuestionAreKept() {
        assertThat(ClaudeCall.of("Hỏi  Claude:\nXếp giúp tôi:\n- Viết chương 3\n- Làm slide"))
                .contains("Xếp giúp tôi:\n- Viết chương 3\n- Làm slide");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Claude ơi", "claude", "chào Claude", "hỏi Claude đi", "gọi Claude", "Claude đâu rồi", "Claude có đó không?",
        "claude ơi có đó không"})
    void callingTheNameAloneAsksNothing(String message) {
        assertThat(ClaudeCall.of(message)).contains("");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Claude là ai", "hôm nay hỏi Claude mấy lần rồi", "mai có gì không", "việc dùng Claude tốn bao nhiêu", "",
        "/tre"})
    void talkingAboutClaudeIsNotACall(String message) {
        assertThat(ClaudeCall.of(message)).isEmpty();
    }

    @Test
    void noTextIsNotACall() {
        assertThat(ClaudeCall.of(null)).isEmpty();
    }
}
