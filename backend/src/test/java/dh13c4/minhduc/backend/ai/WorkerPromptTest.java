package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Loi nhac worker dung phai la ban da do o buoc 3 (SRS H10): sua mot ben ma quen ben kia thi so do trong khoa luan
 * khong con la cua PIS dang chay. Muon doi loi nhac thi do lai truoc (experiment/README.md).
 */
class WorkerPromptTest {

    private static final Path EXPERIMENT = Path.of("..", "experiment");
    private static final Path WORKER = Path.of("..", "worker", "app", "prompts");

    private record Example(String question, List<Map<String, String>> calls) {
    }

    private record Tuning(List<Example> slipExamples) {
    }

    @Test
    void theInstructionsAreTheMeasuredOnes() throws IOException {
        assertThat(lines(WORKER.resolve("slip.txt"))).isEqualTo(lines(EXPERIMENT.resolve("prompts/slip.txt")));
    }

    /** Vi du trong bo do viet nhu nguoi hoi; worker giu san dang 4B nhin thay: du chu, va AGENDA luon co Project. */
    @Test
    void theExamplesAreTheMeasuredOnes() throws IOException {
        JsonMapper json = JsonMapper.builder().build();
        List<Example> measured = json.readValue(
                Files.readString(EXPERIMENT.resolve("questions/tuning.json")), Tuning.class).slipExamples();
        List<Example> used = List.of(
                json.readValue(Files.readString(WORKER.resolve("slip_examples.json")), Example[].class));

        assertThat(used).isNotEmpty().isEqualTo(measured.stream()
                .map(example -> new Example(
                        QuestionReader.expand(example.question()),
                        example.calls().stream().map(WorkerPromptTest::withProject).toList()))
                .toList());
    }

    /** Java nhan ra loi tu choi cua 4B bang dung cau nay, nen loi nhac va cac vi du phai day no viet dung cau do. */
    @Test
    void theAnswerPromptTeachesTheRefusalJavaKnows() throws IOException {
        assertThat(Files.readString(WORKER.resolve("answer.txt"))).contains(WorkAnswers.UNKNOWN);
        assertThat(Files.readString(WORKER.resolve("answer_examples.json")))
                .contains("\"answer\": \"" + WorkAnswers.UNKNOWN + "\"");
    }

    private static Map<String, String> withProject(Map<String, String> call) {
        Map<String, String> complete = new LinkedHashMap<>(call);
        if (call.get("fn").equals("AGENDA")) {
            complete.putIfAbsent("project", null);
        }
        return complete;
    }

    /** So tung dong, vi Git tren Windows co the doi ky tu xuong dong cua mot trong hai file. */
    private static List<String> lines(Path file) throws IOException {
        return Files.readAllLines(file);
    }
}
