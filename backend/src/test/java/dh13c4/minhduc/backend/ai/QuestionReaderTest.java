package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Bo doc cau hoi (SRS H1, H3) phai lam dung nhu ban mau experiment/reader.py: cung mot bo bai experiment/reader.json.
 * So do o buoc 3 chi con dung cho PIS khi hai ben cho cung ket qua.
 */
class QuestionReaderTest {

    /** times: cac khoang phai doc ra, moi khoang la [tu, den]. past: cau hoi ve viec da xong, bo trong la khong. */
    record TimeCase(String text, List<List<LocalDate>> times, Boolean past) {
    }

    record PartsCase(String text, List<String> asks) {
    }

    record WordsCase(String text, String full) {
    }

    private record Exam(LocalDate today, List<TimeCase> cases, List<PartsCase> asks, List<WordsCase> words) {
    }

    private static Exam exam() throws IOException {
        return JsonMapper.builder()
                .build()
                .readValue(Files.readString(Path.of("..", "experiment", "reader.json")), Exam.class);
    }

    static Stream<TimeCase> timeCases() throws IOException {
        return exam().cases().stream();
    }

    static Stream<PartsCase> partsCases() throws IOException {
        return exam().asks().stream();
    }

    static Stream<WordsCase> wordsCases() throws IOException {
        return exam().words().stream();
    }

    @ParameterizedTest
    @MethodSource("timeCases")
    void readsTheSameDatesAsTheMeasuredReader(TimeCase question) throws IOException {
        String text = QuestionReader.expand(question.text());

        List<DateSpan> read = QuestionReader.times(text, exam().today(), Boolean.TRUE.equals(question.past()));

        assertThat(read).extracting(span -> List.of(span.from(), span.to())).isEqualTo(question.times());
    }

    @ParameterizedTest
    @MethodSource("partsCases")
    void cutsQuestionsLikeTheMeasuredReader(PartsCase question) {
        assertThat(QuestionReader.parts(QuestionReader.expand(question.text()))).isEqualTo(question.asks());
    }

    @ParameterizedTest
    @MethodSource("wordsCases")
    void spellsOutShortFormsLikeTheMeasuredReader(WordsCase question) {
        assertThat(QuestionReader.expand(question.text())).isEqualTo(question.full());
    }

    @Test
    void theExamIsNotEmpty() throws IOException {
        assertThat(exam().cases()).hasSizeGreaterThan(130);
        assertThat(exam().asks()).hasSizeGreaterThan(20);
        assertThat(exam().words()).hasSizeGreaterThan(5);
    }

    @Test
    void anImpossibleDateIsIgnored() {
        assertThat(QuestionReader.times("ngày 31/2 có gì", LocalDate.of(2026, 12, 16), false)).isEmpty();
    }

    @Test
    void aSpanContainsBothEnds() {
        DateSpan week = new DateSpan(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20));

        assertThat(week.contains(LocalDate.of(2026, 12, 14))).isTrue();
        assertThat(week.contains(LocalDate.of(2026, 12, 20))).isTrue();
        assertThat(week.contains(LocalDate.of(2026, 12, 21))).isFalse();
    }
}
