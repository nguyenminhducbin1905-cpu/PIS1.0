package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Loi nhac cua worker phai khop voi phan viec Java lam truoc va sau 4B (SRS H1, H6). Muon doi loi nhac thi do lai truoc
 * (experiment/README.md): spike.py va rag.py goi thang ma cua worker, nen cai duoc do la cai PIS dang chay.
 */
class WorkerPromptTest {

    private static final Path PROMPTS = Path.of("..", "worker", "app", "prompts");

    private record Example(String question, String need, List<Map<String, String>> calls) {
    }

    /** Java viet du chu viet tat truoc khi gui, nen cau hoi trong vi du cung phai viet nhu vay. */
    @Test
    void theExamplesLookLikeWhatJavaSends() throws IOException {
        List<Example> examples = List.of(JsonMapper.builder().build()
                .readValue(Files.readString(PROMPTS.resolve("slip_examples.json")), Example[].class));

        assertThat(examples).isNotEmpty().allSatisfy(example -> {
            assertThat(QuestionReader.expand(example.question())).isEqualTo(example.question());
            assertThat(example.calls()).isNotEmpty()
                    .allSatisfy(call -> assertThat(AiFunction.valueOf(call.get("fn"))).isNotNull());
        });
    }

    /** Java nhan ra loi tu choi cua 4B bang dung cau nay, nen loi nhac va cac vi du phai day no viet dung cau do. */
    @Test
    void theAnswerPromptTeachesTheRefusalJavaKnows() throws IOException {
        assertThat(Files.readString(PROMPTS.resolve("answer.txt"))).contains(WorkAnswers.UNKNOWN);
        assertThat(Files.readString(PROMPTS.resolve("answer_examples.json")))
                .contains("\"answer\": \"" + WorkAnswers.UNKNOWN + "\"");
    }
}
