package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cach tim cua PIS phai cho cung ket qua voi experiment/rag.py, ban da dung de chon cach tim va nguong (SRS H5): ca hai
 * cung lam bo bai experiment/ranking.json.
 */
class PassageRankingTest {

    private record Text(String text, Double similarity) {
    }

    private record Case(String name, String keyword, List<Text> passages, List<String> best) {

        @Override
        public String toString() {
            return name;
        }
    }

    private record Source(String name, String question, String answer, List<String> passages, List<String> used) {

        @Override
        public String toString() {
            return name;
        }
    }

    private record Exercises(List<Case> cases, List<Source> sources) {
    }

    private static Exercises exercises() throws IOException {
        String json = Files.readString(Path.of("..", "experiment", "ranking.json"));
        return JsonMapper.builder().build().readValue(json, Exercises.class);
    }

    static Stream<Case> cases() throws IOException {
        return exercises().cases().stream();
    }

    static Stream<Source> sources() throws IOException {
        return exercises().sources().stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void picksTheSamePassagesAsTheMeasuredVersion(Case item) {
        List<Passage> passages = new ArrayList<>();
        item.passages().forEach(text ->
                passages.add(new Passage(PassageKind.MEMORY, passages.size() + 1, text.text(), text.similarity())));

        assertThat(PassageRanking.best(item.keyword(), passages)).extracting(Passage::content)
                .containsExactlyElementsOf(item.best());
    }

    /** Loi nhac qua dai thi Ollama tu choi (H7), nen gap doan dai thi dua it doan hon. */
    @Test
    void stopsBeforeThePassagesNoLongerFitThePrompt() {
        List<Passage> passages = IntStream.rangeClosed(1, 7)
                .mapToObj(id -> new Passage(PassageKind.TASK, id, id + "x".repeat(999), 1 - id / 100.0))
                .toList();

        assertThat(PassageRanking.best("tìm", passages)).extracting(Passage::id).containsExactly(1L, 2L, 3L, 4L, 5L);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("sources")
    void namesTheSameSourcesAsTheMeasuredVersion(Source item) {
        List<Passage> passages = new ArrayList<>();
        item.passages().forEach(text -> passages.add(new Passage(PassageKind.MEMORY, passages.size() + 1, text, null)));

        assertThat(PassageRanking.usedIn(item.answer(), item.question(), passages)).extracting(Passage::content)
                .containsExactlyElementsOf(item.used());
    }
}
