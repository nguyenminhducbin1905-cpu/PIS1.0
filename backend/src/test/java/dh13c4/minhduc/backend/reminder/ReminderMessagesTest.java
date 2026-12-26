package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Noi dung tin nhac (SRS R12): chu thuong, gio theo mui gio tai khoan, ghi chu tre khi gui bu. */
class ReminderMessagesTest {

    static Stream<Arguments> lateTexts() {
        return Stream.of(
                Arguments.of(Duration.ofMinutes(5), "trễ 5 phút"),
                Arguments.of(Duration.ofHours(3), "trễ 3 giờ"),
                Arguments.of(Duration.ofMinutes(135), "trễ 2 giờ 15 phút"),
                Arguments.of(Duration.ofHours(27), "trễ 1 ngày 3 giờ"),
                Arguments.of(Duration.ofDays(2), "trễ 2 ngày"),
                Arguments.of(Duration.ofDays(1).plusMinutes(30), "trễ 1 ngày"));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("lateTexts")
    void lateTextKeepsTheTwoLargestUnits(Duration late, String expected) {
        assertThat(ReminderMessages.lateText(late)).isEqualTo(expected);
    }

    @Test
    void aTaskMessageShowsTheDueTime() {
        assertThat(ReminderMessages.forTask("Nộp CV", LocalDateTime.parse("2026-12-27T23:59"), null, Optional.empty()))
                .isEqualTo("Thưa cậu, đừng quên: Nộp CV\nHạn: 23:59 27/12/2026");
    }

    @Test
    void aTaskWithoutDueDateShowsOnlyTheTitle() {
        assertThat(ReminderMessages.forTask("Đọc TOEIC", null, null, Optional.empty()))
                .isEqualTo("Thưa cậu, đừng quên: Đọc TOEIC");
    }

    @Test
    void aLateMessageCarriesTheDelay() {
        assertThat(ReminderMessages.forTask("Đọc TOEIC", null, null, Optional.of(Duration.ofHours(13))))
                .isEqualTo("Thưa cậu, đừng quên: Đọc TOEIC\n(Trễ 13 giờ)");
    }

    @Test
    void eventMessagesShowTheStartOrTheDay() {
        assertThat(ReminderMessages.forEvent("Thể dục sáng", LocalDateTime.parse("2026-12-21T05:00"), false, null,
                Optional.empty())).isEqualTo("Thưa cậu, có lịch: Thể dục sáng\nBắt đầu: 05:00 21/12/2026");
        assertThat(ReminderMessages.forEvent("Báo cáo tiến độ KLTN", LocalDateTime.parse("2027-01-08T00:00"), true,
                null, Optional.empty())).isEqualTo("Thưa cậu, có lịch: Báo cáo tiến độ KLTN\nCả ngày 08/01/2027");
    }

    /** Loi dan (R13) in nguyen van, truoc dong noi bi tre. */
    @Test
    void theNoteIsPrintedAsWritten() {
        assertThat(ReminderMessages.forEvent("Họp nhóm", LocalDateTime.parse("2026-12-29T15:00"), false,
                "mang laptop\nvà *bản in*", Optional.of(Duration.ofMinutes(10)))).isEqualTo("""
                Thưa cậu, có lịch: Họp nhóm
                Bắt đầu: 15:00 29/12/2026
                Dặn: mang laptop
                và *bản in*
                (Trễ 10 phút)""");
        assertThat(ReminderMessages.forTask("Nộp CV", null, "kèm ảnh", Optional.empty()))
                .isEqualTo("Thưa cậu, đừng quên: Nộp CV\nDặn: kèm ảnh");
    }

    @Test
    void skippedLogLinesNameTheReason() {
        assertThat(ReminderMessages.skipped(SkipReason.LATE)).isEqualTo("Bỏ qua: đã quá cửa sổ gửi bù");
        assertThat(ReminderMessages.skipped(SkipReason.TARGET_CLOSED)).isEqualTo("Bỏ qua: việc đã đóng");
    }
}
