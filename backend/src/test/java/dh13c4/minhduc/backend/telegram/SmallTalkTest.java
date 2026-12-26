package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.SmallTalk.ACKNOWLEDGE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.CALLED;
import static dh13c4.minhduc.backend.telegram.SmallTalk.DONE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.GOODBYE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.GOOD_NIGHT;
import static dh13c4.minhduc.backend.telegram.SmallTalk.GREETING;
import static dh13c4.minhduc.backend.telegram.SmallTalk.HOW_ARE_YOU;
import static dh13c4.minhduc.backend.telegram.SmallTalk.INTRODUCE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.PRAISE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.THANKS;
import static dh13c4.minhduc.backend.telegram.SmallTalk.TIRED;
import static dh13c4.minhduc.backend.telegram.SmallTalk.WISHES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Nhan cau xa giao (SRS QG2): nhan ca khong dau, kem chu dem; con mot chu la thi coi la cau hoi, khong nhan. */
class SmallTalkTest {

    @Test
    void everydayPhrasesAreRecognised() {
        assertAll(GREETING, "chào", "Xin chào!", "chào quản gia", "Chào buổi sáng", "hi", "pis ơi", "chao pis nhe");
        assertAll(CALLED, "có ai ở đây không", "co ai o day k", "Có ai không?", "PIS đâu rồi",
                "PIS ơi có đó không", "alo có ai không",
                "còn đó không", "quản gia ơi, nghe không", "chào, có ai trong nhóm không ạ");
        assertAll(THANKS, "cảm ơn", "cám ơn nhiều nhé", "cam on ban", "thanks", "ok cảm ơn");
        assertAll(GOOD_NIGHT, "ngủ ngon", "chúc ngủ ngon", "tôi đi ngủ đây", "cảm ơn, ngủ ngon nhé");
        assertAll(GOODBYE, "tạm biệt", "bye bye", "chào tạm biệt", "đi đây");
        assertAll(HOW_ARE_YOU, "khỏe không", "chào, bạn khỏe không?", "khoe ko", "dạo này thế nào rồi");
        assertAll(INTRODUCE, "bạn là ai", "bạn làm được gì vậy", "help", "/start", "/help");
        assertAll(PRAISE, "giỏi quá", "tuyệt vời", "hay lắm");
        assertAll(TIRED, "mệt quá", "buồn ngủ quá", "chán quá");
        assertAll(WISHES, "giáng sinh vui vẻ nhé", "chúc mừng năm mới");
        assertAll(ACKNOWLEDGE, "ok", "ừ", "vâng", "được rồi", "👍");
        assertAll(DONE, "xong", "xong rồi nhé", "tôi làm xong hết rồi", "đã hoàn thành", "xong rồi, cảm ơn, ngủ ngon");
    }

    @Test
    void aGreetingNeverSwallowsAQuestion() {
        for (String question : List.of(
                "chào, mai có gì không", "cảm ơn cô Hạnh chưa", "hôm nay thế nào", "ok vậy tuần này còn hạn nào",
                "đi ngủ lúc mấy giờ thì đủ", "xong CV chưa", "bạn", "đau rồi", "có ai gọi tôi không",
                "?", "", "   ", "/homnay mai")) {
            assertThat(SmallTalk.of(question)).as(question).isEmpty();
        }
        assertThat(SmallTalk.of(null)).isEmpty();
    }

    /**
     * Cau hoi cua thuc nghiem khoa luan khong bao gio duoc tra loi bang cau soan san. Chi in ma cau, khong in chu cua
     * cau. Bo qua khi thu muc experiment/ khong co (vi du build trong image).
     */
    @Test
    void noExperimentQuestionIsMistakenForSmallTalk() throws IOException {
        Path file = Path.of("../experiment/questions/test.json");
        assumeTrue(Files.exists(file));

        List<Map<String, Object>> questions = JsonPath.read(Files.readString(file), "$.questions");

        assertThat(questions).hasSize(30).allSatisfy(question -> {
            assertThat(SmallTalk.of((String) question.get("text")).isPresent()).as("%s", question.get("id")).isFalse();
            assertThat(SmallTalk.of((String) question.get("plain")).isPresent()).as("%s", question.get("id")).isFalse();
        });
    }

    private static void assertAll(SmallTalk expected, String... texts) {
        for (String text : texts) {
            assertThat(SmallTalk.of(text)).as(text).contains(expected);
        }
    }
}
