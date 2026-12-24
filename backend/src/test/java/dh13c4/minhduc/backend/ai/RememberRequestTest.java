package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Khi nao mot cau la loi nho ghi lai, va phan nao cua cau la dieu can nho (SRS H12). */
class RememberRequestTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "nhớ giúp tôi là cô Hạnh nhận bài qua email | Cô Hạnh nhận bài qua email",
        "Nhớ giúp mình: bác Sơn thu tiền ngày 5     | Bác Sơn thu tiền ngày 5",
        "nho giup t la bac son thu tien ngay 5      | Bac son thu tien ngay 5",
        "nhớ hộ t điều này nhé, Quân hay đến muộn   | Quân hay đến muộn",
        "Ghi nhớ: wifi hỏi ở quầy lễ tân            | Wifi hỏi ở quầy lễ tân",
        "ghi nhớ tôi đi giày cỡ 41                  | Tôi đi giày cỡ 41",
        "hãy nhớ rằng mẹ gọi sau 20h                | Mẹ gọi sau 20h",
        "nhờ bạn ghi lại giúp mình mẹ thích hoa cúc | Mẹ thích hoa cúc",
        "lưu lại giùm t là Vy mặc áo cỡ S           | Vy mặc áo cỡ S",
        "nhớ là 22h thì không nhắn cho cô nữa       | 22h thì không nhắn cho cô nữa"
    })
    void keepsOnlyWhatShouldBeRemembered(String message, String content) {
        assertThat(RememberRequest.of(message)).contains(content);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "nhớ mẹ quá",
        "nhớ là cô Hạnh dặn gì nhỉ",
        "nho la co hanh dan gi vay",
        "nhớ là cô Hạnh dặn gì?",
        "t nhớ là sau mấy giờ tối thì không nên viết bài nữa nhỉ",
        "mình nhớ là cô Hạnh dặn rồi",
        "lưu ý gì khi nộp bài",
        "ghi nhớ",
        "nhớ giúp tôi nhé",
        "cô Hạnh nhớ giúp ai"
    })
    void anythingElseIsAQuestion(String message) {
        assertThat(RememberRequest.of(message)).isEmpty();
    }

    /** Bat nham mot cau hoi thi cau do khong bao gio toi duoc AI, va so do cua thuc nghiem sai theo. */
    @Test
    void noQuestionOfTheExperimentIsMistakenForARequest() throws IOException {
        List<String> questions = new ArrayList<>();
        for (String file : List.of("questions/test.json", "questions/search.json", "questions/tuning.json",
                "asks/practice.json", "asks/test.json")) {
            JsonNode root = JsonMapper.builder().build().readTree(Path.of("..", "experiment", file).toFile());
            for (String field : List.of("text", "plain")) {
                root.findValuesAsString(field).forEach(questions::add);
            }
        }

        assertThat(questions).hasSizeGreaterThan(400);
        assertThat(questions).allSatisfy(question -> assertThat(RememberRequest.of(question)).isEmpty());
    }
}
