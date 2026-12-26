package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Cau tra loi cua trang Tro ly viet thanh mot tin Telegram (SRS TG7): du y nhu tren web, va bot van chi doc. */
class TelegramQuestionsTest {

    private final ChatService chat = mock(ChatService.class);
    private final TelegramQuestions questions = new TelegramQuestions(chat);

    @Test
    void anAnswerSaysWhatWasUnderstoodFirst() {
        reply(AnswerResponse.of(AiFunction.TODAY, "việc hôm nay, Thứ Tư, 14/07/2032", "Quá hạn: 1\n• Nộp CV"));

        assertThat(questions.answer("hôm nay có gì")).isEqualTo("""
                Tôi hiểu: việc hôm nay, Thứ Tư, 14/07/2032
                Quá hạn: 1
                • Nộp CV""");
    }

    @Test
    void aQuestionWithTwoPartsGetsBothAnswers() {
        reply(AnswerResponse.of(AiFunction.AGENDA, "lịch và việc có hạn Thứ Năm", "Không có sự kiện hay việc có hạn."),
                AnswerResponse.of(AiFunction.SEARCH, "tìm \"cô dặn\"", "Cô dặn mang laptop."));

        assertThat(questions.answer("mai có gì và cô dặn gì")).isEqualTo("""
                Tôi hiểu: lịch và việc có hạn Thứ Năm
                Không có sự kiện hay việc có hạn.

                Tôi hiểu: tìm "cô dặn"
                Cô dặn mang laptop.""");
    }

    @Test
    void sourcesQuoteMemoryButOnlyNameTasksAndEvents() {
        reply(found("Cô Hạnh nhận bài qua email.",
                new SourceResponse(PassageKind.MEMORY, "Cô Hạnh nhận bài qua email. Trước 17:00 thứ Sáu"),
                new SourceResponse(PassageKind.TASK, "Gửi bản nháp cho cô Hạnh. Kèm bảng điểm và số điện thoại"),
                new SourceResponse(PassageKind.EVENT, "Gặp cô Hạnh. Phòng 305. Mang theo quyển")));

        assertThat(questions.answer("cô Hạnh nhận bài kiểu gì")).isEqualTo("""
                Tôi hiểu: tìm "cô Hạnh nhận bài"
                Cô Hạnh nhận bài qua email.

                Dựa vào:
                • Memory: Cô Hạnh nhận bài qua email. Trước 17:00 thứ Sáu
                • Task: Gửi bản nháp cho cô Hạnh
                • Lịch: Gặp cô Hạnh""");
    }

    @Test
    void notKnowingHasNoSources() {
        reply(found(WorkAnswers.UNKNOWN));

        assertThat(questions.answer("cô Hạnh bao nhiêu tuổi")).isEqualTo("""
                Tôi hiểu: tìm "cô Hạnh nhận bài"
                Không biết: PIS chưa có dữ liệu này""");
    }

    @Test
    void theBotDoesNotWriteMemoryAndSaysWhereToDoIt() {
        reply(AnswerResponse.memoryDraft("Tiệm in đóng cửa lúc 18h"));

        assertThat(questions.answer("nhớ giúp tôi là tiệm in đóng cửa lúc 18h"))
                .isEqualTo("Qua tin nhắn tôi chưa ghi vào Memory được. Cậu mở trang Trợ lý, nhắn lại câu này rồi bấm Lưu"
                        + " giúp tôi.");
    }

    @Test
    void whenTheAiCannotAnswerTheBotSaysWhyAndWhatStillWorks() {
        assertThat(failing(AiOutcome.OFFLINE)).startsWith("AI đang nghỉ, thưa cậu.").contains("/homnay, /tre, /tuan");
        assertThat(failing(AiOutcome.TIMEOUT)).startsWith("AI trả lời lâu quá nên tôi đã dừng.").contains("/homnay");
        assertThat(failing(AiOutcome.FAILED)).startsWith("AI gặp lỗi khi đọc câu này.");
    }

    @Test
    void aQuestionTooLongForTheModelIsNotAsked() {
        assertThat(questions.answer("a".repeat(501))).isEqualTo("Câu này dài quá 500 ký tự, cậu hỏi ngắn lại giúp tôi.");
        verifyNoInteractions(chat);

        reply(AnswerResponse.withoutAi("vừa đủ"));
        assertThat(questions.answer("a".repeat(500))).isEqualTo("vừa đủ");
    }

    private void reply(AnswerResponse... answers) {
        when(chat.ask(any())).thenReturn(new ChatResponse(List.of(answers)));
    }

    private static AnswerResponse found(String text, SourceResponse... sources) {
        return new AnswerResponse("tìm \"cô Hạnh nhận bài\"", AiFunction.SEARCH, null, null, null, null, text,
                List.of(sources), null);
    }

    private String failing(AiOutcome outcome) {
        doThrow(new AiUnavailableException(outcome, "ly do cho log")).when(chat).ask(any());
        String message = questions.answer("mai có gì");
        assertThat(message).doesNotContain("ly do cho log");
        return message;
    }
}
