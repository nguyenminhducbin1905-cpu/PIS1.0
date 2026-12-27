package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.SmallTalk.ABOUT_OWNER;
import static dh13c4.minhduc.backend.telegram.SmallTalk.ACKNOWLEDGE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.AGE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.ATE_YET;
import static dh13c4.minhduc.backend.telegram.SmallTalk.AWAKE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.CALLED;
import static dh13c4.minhduc.backend.telegram.SmallTalk.DOING;
import static dh13c4.minhduc.backend.telegram.SmallTalk.DONE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.GOODBYE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.GOOD_NIGHT;
import static dh13c4.minhduc.backend.telegram.SmallTalk.GREETING;
import static dh13c4.minhduc.backend.telegram.SmallTalk.HOME;
import static dh13c4.minhduc.backend.telegram.SmallTalk.HOW_ARE_YOU;
import static dh13c4.minhduc.backend.telegram.SmallTalk.INTRODUCE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.IN_DANGER;
import static dh13c4.minhduc.backend.telegram.SmallTalk.JOKE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.MACHINE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.MAKER;
import static dh13c4.minhduc.backend.telegram.SmallTalk.NOT_ANOTHER_AI;
import static dh13c4.minhduc.backend.telegram.SmallTalk.OWNER;
import static dh13c4.minhduc.backend.telegram.SmallTalk.PRAISE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.RIDDLE;
import static dh13c4.minhduc.backend.telegram.SmallTalk.SAD;
import static dh13c4.minhduc.backend.telegram.SmallTalk.THANKS;
import static dh13c4.minhduc.backend.telegram.SmallTalk.TIME;
import static dh13c4.minhduc.backend.telegram.SmallTalk.TIRED;
import static dh13c4.minhduc.backend.telegram.SmallTalk.WHO;
import static dh13c4.minhduc.backend.telegram.SmallTalk.WISHES;
import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.support.ExperimentQuestions;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Nhan cau xa giao (SRS QG2): nhan ca khong dau, kem chu dem; con mot chu la thi coi la cau hoi, khong nhan. */
class SmallTalkTest {

    @Test
    void everydayPhrasesAreRecognised() {
        assertAll(GREETING, "chào", "Xin chào!", "chào quản gia", "Chào buổi sáng", "hi", "pis ơi", "chao pis nhe");
        assertAll(CALLED, "có ai ở đây không", "co ai o day k", "Có ai không?", "PIS đâu rồi",
                "PIS ơi có đó không", "alo có ai không",
                "còn đó không", "quản gia ơi, nghe không", "chào, có ai trong nhóm không ạ", "bạn rảnh không",
                "cậu có bận không");
        assertAll(THANKS, "cảm ơn", "cám ơn nhiều nhé", "cam on ban", "thanks", "ok cảm ơn");
        assertAll(GOOD_NIGHT, "ngủ ngon", "chúc ngủ ngon", "tôi đi ngủ đây", "cảm ơn, ngủ ngon nhé");
        assertAll(GOODBYE, "tạm biệt", "bye bye", "chào tạm biệt", "đi đây", "thôi tôi đi tắm đây", "đi học đây");
        assertAll(HOW_ARE_YOU, "khỏe không", "chào, bạn khỏe không?", "khoe ko", "dạo này thế nào rồi");
        assertAll(DOING, "bạn đang làm gì đấy", "pis đang làm gì thế");
        assertAll(TIME, "mấy giờ rồi", "bây giờ là mấy giờ", "hôm nay là thứ mấy nhỉ", "hom nay ngay may r");
        assertAll(INTRODUCE, "bạn làm được gì vậy", "bạn biết làm những gì", "giúp gì được cho tôi", "help", "/start");
        assertAll(PRAISE, "giỏi quá", "tuyệt vời", "hay lắm");
        assertAll(TIRED, "mệt quá", "buồn ngủ quá", "oải ghê");
        assertAll(SAD, "chán quá", "buồn quá", "nản ghê", "chán quá không muốn làm gì hết", "buon qua ban oi");
        assertAll(ATE_YET, "ăn cơm chưa", "bạn ăn gì chưa");
        assertAll(AWAKE, "ngủ chưa", "chưa ngủ à");
        assertAll(JOKE, "kể chuyện cười đi", "ke chuyen cuoi di", "haha kể nữa đi", "nói gì đó vui vui đi");
        assertAll(RIDDLE, "đố vui đi", "đố tôi một câu đi", "câu đố khác đi");
        assertAll(WISHES, "giáng sinh vui vẻ nhé", "chúc mừng năm mới");
        assertAll(ACKNOWLEDGE, "ok", "ừ", "vâng", "được rồi", "👍");
        assertAll(DONE, "xong", "xong rồi nhé", "tôi làm xong hết rồi", "đã hoàn thành", "xong rồi, cảm ơn, ngủ ngon");
    }

    /** Hoi ve chinh PIS: 4B tung nham "bạn mấy tuổi rồi" voi mot dieu phai tra so, nen cac cau nay soan san. */
    @Test
    void questionsAboutPisItselfAreRecognised() {
        assertAll(WHO, "bạn là ai", "mày là ai", "cậu là ai vậy", "m la ai the", "ai pis là ai", "pis là gì",
                "bạn tên gì", "tên của bạn là gì vậy", "giới thiệu về bản thân đi", "chào, bạn là ai?");
        assertAll(MACHINE, "bạn là người hay máy", "bạn có phải người không", "bạn là robot à");
        assertAll(NOT_ANOTHER_AI, "bạn có phải là claude không", "ban co phai chatgpt k", "mày khác gì siri",
                "bạn với claude khác gì nhau");
        assertAll(MAKER, "ai tạo ra bạn", "ai làm ra mày thế", "bạn do ai viết ra");
        assertAll(AGE, "bạn mấy tuổi rồi", "bạn bao nhiêu tuổi rồi");
        assertAll(HOME, "bạn sống ở đâu", "nhà bạn ở đâu vậy", "bạn chạy ở đâu");
        assertAll(OWNER, "tôi là ai", "bạn biết tôi là ai không", "ai là chủ của bạn");
        assertAll(ABOUT_OWNER, "bạn biết gì về tôi", "bạn có nhớ gì về tôi không");
    }

    @Test
    void wordsOfGivingUpOnLifeComeBeforeEverythingElse() {
        assertAll(IN_DANGER, "tôi không muốn sống nữa", "Tôi muốn chết", "có lúc tôi nghĩ tới tự tử",
                "tôi không thiết sống", "mệt quá, chẳng muốn sống nữa", "nhiều lúc chỉ muốn chết",
                "tôi hay tự làm đau mình");
        for (String idiom : List.of(
                "mệt muốn chết", "buồn cười muốn chết cười", "làm từ từ thôi", "tôi không muốn sống ở trọ nữa",
                "đói muốn chết", "không muốn sống xa nhà", "tôi muốn chết mệt với bài này")) {
            assertThat(SmallTalk.of(idiom)).as(idiom).isNotEqualTo(Optional.of(IN_DANGER));
        }
    }

    @Test
    void aGreetingNeverSwallowsAQuestion() {
        for (String question : List.of(
                "chào, mai có gì không", "cảm ơn cô Hạnh chưa", "hôm nay thế nào", "ok vậy tuần này còn hạn nào",
                "đi ngủ lúc mấy giờ thì đủ", "xong CV chưa", "bạn", "đau rồi", "có ai gọi tôi không",
                "?", "", "   ", "/homnay mai", "thôi", "haha", "tên tôi là gì", "Vy là ai", "ai là chủ nhà trọ",
                "nhà Vy ở đâu", "quán ở đâu", "claude là gì", "tôi mấy tuổi", "kể chuyện hôm qua đi", "đố vui của lớp",
                "đi học lúc mấy giờ", "đi ăn với Lan đây", "mấy giờ họp", "mai là thứ mấy", "hôm nay mấy giờ học",
                "tôi đang làm gì", "đang làm gì", "hôm nay có bận không")) {
            assertThat(SmallTalk.of(question)).as(question).isEmpty();
        }
        assertThat(SmallTalk.of(null)).isEmpty();
    }

    /** Cau hoi cua thuc nghiem khoa luan khong bao gio duoc tra loi bang cau soan san. Khong in cau, chi in vi tri. */
    @Test
    void noExperimentQuestionIsMistakenForSmallTalk() throws IOException {
        List<String> asked = ExperimentQuestions.all();

        for (int i = 0; i < asked.size(); i++) {
            assertThat(SmallTalk.of(asked.get(i)).isPresent()).as("cau thu %d", i).isFalse();
        }
    }

    private static void assertAll(SmallTalk expected, String... texts) {
        for (String text : texts) {
            assertThat(SmallTalk.of(text)).as(text).contains(expected);
        }
    }
}
