package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dh13c4.minhduc.backend.telegram.BotAnswer;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Cau tra loi cua trang Tro ly viet thanh mot tin Telegram (SRS TG7): du y nhu tren web, va bot van chi doc. */
class TelegramQuestionsTest {

    private final ChatService chat = mock(ChatService.class);
    private final ChangeDrafts changes = mock(ChangeDrafts.class);
    private final TelegramQuestions questions = new TelegramQuestions(chat, changes);

    @Test
    void anAnswerSaysWhatWasUnderstoodFirst() {
        reply(AnswerResponse.of(AiFunction.TODAY, "việc hôm nay, Thứ Tư, 14/07/2032", "Quá hạn: 1\n• Nộp CV"));

        assertThat(questions.answer("hôm nay có gì").text()).isEqualTo("""
                Tôi hiểu: việc hôm nay, Thứ Tư, 14/07/2032
                Quá hạn: 1
                • Nộp CV""");
    }

    @Test
    void aQuestionWithTwoPartsGetsBothAnswers() {
        reply(AnswerResponse.of(AiFunction.AGENDA, "lịch và việc có hạn Thứ Năm", "Không có sự kiện hay việc có hạn."),
                AnswerResponse.of(AiFunction.SEARCH, "tìm \"cô dặn\"", "Cô dặn mang laptop."));

        assertThat(questions.answer("mai có gì và cô dặn gì").text()).isEqualTo("""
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

        assertThat(questions.answer("cô Hạnh nhận bài kiểu gì").text()).isEqualTo("""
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

        assertThat(questions.answer("cô Hạnh bao nhiêu tuổi").text()).isEqualTo("""
                Tôi hiểu: tìm "cô Hạnh nhận bài"
                Không biết: PIS chưa có dữ liệu này""");
    }

    @Test
    void theBotDoesNotWriteMemoryAndSaysWhereToDoIt() {
        reply(AnswerResponse.memoryDraft("Tiệm in đóng cửa lúc 18h"));

        assertThat(questions.answer("nhớ giúp tôi là tiệm in đóng cửa lúc 18h").text())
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
        assertThat(questions.answer("a".repeat(501)).text())
                .isEqualTo("Câu này dài quá 500 ký tự, cậu hỏi ngắn lại giúp tôi.");
        verifyNoInteractions(chat);

        reply(AnswerResponse.withoutAi("vừa đủ"));
        assertThat(questions.answer("a".repeat(500)).text()).isEqualTo("vừa đủ");
    }

    /** Nut Hoi Claude trong nhom (TG8) can biet hai dieu nay; cung luat voi trang Tro ly. */
    @Test
    void anAnswerSaysWhetherTheAiWasAskedAndForWhichProject() {
        reply(AnswerResponse.of(AiFunction.TODAY, "a", "a"), ofProject(7L), ofProject(8L));
        assertThat(questions.answer("mai có gì")).extracting(BotAnswer::fromAi, BotAnswer::projectId)
                .containsExactly(true, 7L);

        reply(AnswerResponse.of(AiFunction.NONE, "a", "a"));
        assertThat(questions.answer("mai có gì")).extracting(BotAnswer::fromAi, BotAnswer::projectId)
                .containsExactly(true, null);

        reply(AnswerResponse.memoryDraft("a"));
        assertThat(questions.answer("nhớ giúp tôi là a").fromAi()).as("chi ghi nho, khong hoi AI").isFalse();

        assertThat(questions.answer("a".repeat(501)).fromAi()).as("dai voi AI trong nha, nhung Claude van nhan").isTrue();

        doThrow(new AiUnavailableException(AiOutcome.OFFLINE, "tat")).when(chat).ask(any());
        assertThat(questions.answer("mai có gì").fromAi()).as("AI nghi thi cang can Claude").isTrue();
    }

    private static AnswerResponse ofProject(Long projectId) {
        return new AnswerResponse("a", AiFunction.TASKS, null, null, projectId, "zz", "a", null, null);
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
        String message = questions.answer("mai có gì").text();
        assertThat(message).doesNotContain("ly do cho log");
        return message;
    }
}
