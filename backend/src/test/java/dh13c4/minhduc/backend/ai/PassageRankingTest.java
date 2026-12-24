package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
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

    private record Cases(List<Case> cases) {
    }

    static Stream<Case> cases() throws IOException {
        String json = Files.readString(Path.of("..", "experiment", "ranking.json"));
        return JsonMapper.builder().build().readValue(json, Cases.class).cases().stream();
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
}
