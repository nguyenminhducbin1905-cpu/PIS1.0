package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.telegram.RecentTalk.Turn;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Luat cua phan tro chuyen (SRS QG6). Cac loi dap o day la loi qwen3.5:4b da viet that luc thu. */
class TalkRulesTest {

    // ---- Tin nao la hoi so ----

    @ParameterizedTest
    @ValueSource(strings = {
        "còn việc nào trễ không", "hôm nay còn gì không", "việc hôm nay", "tuần này xong mấy việc rồi", "lịch thứ sáu",
        "tháng này dời hạn mấy lần", "Hôm nay mình còn phải làm gì nữa?", "giờ t nên lo cái gì trước", "xong chưa",
        "nộp báo cáo hạn nào", "tiến độ khóa luận", "có hẹn ai không", "deadline gần nhất", "trễ mấy cái rồi",
        "cái nào gấp nhất", "nên ưu tiên cái nào", "đang dở cái nào", "có quên gì không", "khóa luận tới đâu rồi",
        "điểm lại hôm nay", "tóm tắt tuần này", "kế hoạch ngày mai"})
    void aQuestionAboutWorkIsAboutTheBook(String message) {
        assertThat(TalkRules.asksAboutTheBook(message)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "chán quá không có gì làm", "chẳng có việc gì làm chán ghê", "đi du lịch Đà Lạt nên mang gì",
        "viết câu từ chối cho lịch sự", "kể tôi nghe một chuyện lịch sử", "có gì vui không", "có gì mới không",
        "làm mãi chưa xong", "nên ưu tiên học hay ngủ", "trời lạnh quá", "tối nay ăn gì bây giờ",
        "tôi có kế hoạch đi chơi xa"})
    void talkThatOnlySoundsLikeWorkIsNot(String message) {
        assertThat(TalkRules.asksAboutTheBook(message)).isFalse();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            mai tôi học môn nào            | true  | true
            hôm nay bận không              | true  | true
            nay làm gì                     | true  | true
            thứ 6 mấy giờ họp              | true  | true
            giờ làm sao đây                | true  | false
            giờ nên làm gì                 | true  | false
            còn cái nào nữa không          | true  | false
            làm mãi chưa xong              | false | false
            hôm nay tôi lười quá           | false | false
            chắc mai xin lỗi nó            | false | false
            sợ không kịp nộp khóa luận     | false | false
            bài tập nhiều quá              | false | false
            ngày mai                       | true  | true
            thế còn thứ sáu                | false | true
            khóa luận                      | true  | false
            nay tôi rảnh k                 | true  | true
            hôm nay làm hết chưa nhỉ?      | true  | true""")
    void aListIsWantedOrNot(String message, boolean outOfTheBlue, boolean inATalk) {
        assertThat(TalkRules.asksForAList(message, false)).as("chua tro chuyen").isEqualTo(outOfTheBlue);
        assertThat(TalkRules.asksForAList(message, true)).as("dang tro chuyen").isEqualTo(inATalk);
    }

    @Test
    void aRequestNamesSomethingToDo() {
        for (String request : List.of(
                "đặt pizza giúp tôi", "gọi tôi dậy lúc 6h nhé", "hát một bài đi", "hẹn giờ 10 phút đi", "bật nhạc lên đi",
                "viết email xin cô cho nghỉ học ngày mai")) {
            assertThat(TalkRules.asksForSomethingToBeDone(request)).as(request).isTrue();
        }
        for (String told : List.of("tối nay tôi ngủ sớm", "máy tính tôi bị đơ hoài", "mai tôi đi Đà Lạt với bạn")) {
            assertThat(TalkRules.asksForSomethingToBeDone(told)).as(told).isFalse();
        }
    }

    @Test
    void aShortPhraseWithoutAQuestionNamesSomething() {
        assertThat(TalkRules.namesSomething("dự án PIS 2.0")).isTrue();
        assertThat(TalkRules.namesSomething("khóa luận")).isTrue();
        assertThat(TalkRules.namesSomething("giờ sao")).isFalse();
        assertThat(TalkRules.namesSomething("chắc mai xin lỗi nó")).isFalse();
    }

    @Test
    void marksAreMissingOnlyWhereThereAreWords() {
        assertThat(TalkRules.withoutMarks("Lam sao de ngu som")).isTrue();
        assertThat(TalkRules.withoutMarks("làm sao")).isFalse();
        assertThat(TalkRules.withoutMarks("1 + 1 = ?")).isFalse();
    }

    // ---- Soat lai loi cua 4B ----

    @ParameterizedTest
    @ValueSource(strings = {
        "Theo sổ tôi ghi, cậu phải xong trước tối nay.", "Tôi chưa ghi lịch cụ thể nào, cậu cứ chơi nhé.",
        "Mọi thứ đều bình thường, chưa thấy việc nào cả.", "Cậu chưa có gì quá hạn đâu.",
        "Tôi chỉ biết cậu là người thích đọc sách, hay chạy bộ.", "Tôi nhớ cậu là người hay đặt câu hỏi.",
        "Tôi chỉ nhớ là nhắc uống thuốc sáng mai thôi. Không có gì để lo cả.", "Tôi không biết cậu làm gì hay ở đâu."})
    void aReplyThatPretendsToKnowIsThrownAway(String reply) {
        assertThat(TalkRules.talk(reply, List.of(), "")).isEmpty();
        assertThat(TalkRules.general(reply, List.of())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "Cậu mở cửa sổ cho thoáng nhé.", "Bị sổ mũi thì cậu uống nước ấm.", "Cậu viết ra một cuốn sổ là nhẹ đầu ngay.",
        "Đi du lịch thì cậu mang áo ấm.", "Cậu nói lịch sự là được.", "Cậu biết tôi vẫn nghe mà.",
        "Tôi không biết bơi, thưa cậu.", "Tôi nhớ rồi, thưa cậu."})
    void ordinaryWordsAreNotMistakenForTheBook(String reply) {
        assertThat(TalkRules.talk(reply, List.of(), "")).isEqualTo(reply);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Cậu ngủ sớm đi. Tôi sẽ gọi cậu lúc sáng.                    | Cậu ngủ sớm đi.
            Tôi đã thêm vào danh sách rồi, thưa cậu.                    | ''
            Cậu cứ để tôi lo phần ghi nhớ nhé. Tối nay nghỉ cho đã.     | Tối nay nghỉ cho đã.
            Đừng lo, tôi sẽ giúp cậu sắp xếp lại ngay hôm nay.          | ''
            Chuyện này buồn thật. Hãy gọi cho bạn, đừng一个人 chịu đựng. | Chuyện này buồn thật.
            Tôi sẽ luôn ở đây nghe cậu.                                 | Tôi sẽ luôn ở đây nghe cậu.
            Chúc mừng sinh nhật 31 tuổi của cậu! Cậu ăn gì ngon chưa?   | Cậu ăn gì ngon chưa?
            Mười giờ tối rồi, cậu nghỉ đi.                              | Mười giờ tối rồi, cậu nghỉ đi.
            Được 9 điểm là giỏi lắm rồi!                                | Được 9 điểm là giỏi lắm rồi!
            Cậu nhắn cho bạn một câu là xong.                           | Cậu nhắn cho bạn một câu là xong.
            Tôi vui khi cậu đã gọi.                                     | Tôi vui khi cậu đã gọi.""")
    void promisesAndInventedNumbersAreCutOut(String written, String shown) {
        assertThat(TalkRules.talk(written, List.of(), "tôi vừa bảo vệ được 9 điểm")).isEqualTo(shown);
    }

    @Test
    void aGeneralAnswerMayUseItsOwnNumbersButNotPromises() {
        assertThat(TalkRules.general("Cậu ngủ 7 tiếng là vừa. Tôi sẽ nhắc cậu lúc 22h.", List.of()))
                .isEqualTo("Cậu ngủ 7 tiếng là vừa.");
    }

    /** Khong con cau nao moi thi thoi, noi lai loi khuyen cu van hon la "không biết". */
    @Test
    void aSentenceItJustSaidIsNotRepeated() {
        List<Turn> turns = List.of(
                new Turn("tôi cãi nhau với bạn", "Cứ để cho nó qua đi một chút, đừng nghĩ ngợi quá nhiều."),
                new Turn("tại tôi nóng quá", "Lần sau nhớ hít thở sâu một chút trước khi nói nhé."));

        assertThat(TalkRules.talk("Đúng rồi, để thời gian làm nguội cơn giận. Lần sau nhớ hít thở sâu một chút trước khi"
                + " mở miệng nhé.", turns, "")).isEqualTo("Đúng rồi, để thời gian làm nguội cơn giận.");
        assertThat(TalkRules.general("Cậu nhắn cho bạn trước một câu. Cứ để cho nó qua đi một chút.", turns))
                .isEqualTo("Cậu nhắn cho bạn trước một câu.");
        assertThat(TalkRules.talk("Lần sau nhớ hít thở sâu một chút trước khi nói nhé.", turns, ""))
                .isEqualTo("Lần sau nhớ hít thở sâu một chút trước khi nói nhé.");
        assertThat(TalkRules.talk("Đúng rồi. Mai tính tiếp nhé.", List.of(new Turn("vậy hả", "Đúng rồi.")), ""))
                .as("cau ngan thi khong xet").isEqualTo("Đúng rồi. Mai tính tiếp nhé.");
    }
}
