package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import dh13c4.minhduc.backend.telegram.RecentTalk;
import dh13c4.minhduc.backend.telegram.RecentTalk.Turn;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PropertiesLoaderUtils;

/**
 * Tro chuyen (SRS QG6, QG7): cau tra loi lay tu so luon duoc uu tien, tung loai tin duoc dap theo cach nao, va dieu gi
 * duoc nho lai. Luat chon tin va soat loi: TalkRulesTest.
 */
class TalkAnswersTest {

    /** Thu Tu 16/12/2026, 20:15 gio Viet Nam. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-16T13:15:00Z"), ZoneOffset.UTC);
    private static final AnswerResponse NOTHING_FOUND =
            AnswerResponse.of(AiFunction.NONE, "câu này nằm ngoài dữ liệu của PIS", WorkAnswers.UNKNOWN);
    private static final AnswerResponse TODAY = AnswerResponse.of(AiFunction.TODAY, "việc hôm nay", "• Nộp CV");

    private static final class FakeModel extends AiWorker {

        private Talked reply = new Talked("UNKNOWN", "", "mo-hinh-gia", 2500, 60);
        private AiUnavailableException failure;
        private final List<FakeWorker.Talked> asked = new ArrayList<>();

        private FakeModel() {
            super("http://127.0.0.1:1");
        }

        private void says(String kind, String text) {
            reply = new Talked(kind, text, "mo-hinh-gia", 2500, 60);
        }

        @Override
        Talked talk(String message, String accented, List<Turn> turns, String now, Duration within) {
            asked.add(new FakeWorker.Talked(message, accented, turns, now));
            if (failure != null) {
                throw failure;
            }
            return reply;
        }
    }

    private final FakeModel model = new FakeModel();
    private final RecentTalk recentTalk = new RecentTalk(CLOCK);
    private final AiRun run = new AiRun(Duration.ofSeconds(20));
    private TalkAnswers talk;

    @BeforeEach
    void prepare() {
        talk = talkAnswers(true);
    }

    // ---- Khi nao thi hoi 4B ----

    @Test
    void whenTheBookHasNothingTheOwnerGetsAnAnswerInTheButlersVoice() {
        model.says("TALK", "Trời lạnh thì cậu quàng khăn vào nhé.");

        AnswerResponse answer = talk.insteadOf(NOTHING_FOUND, "trời lạnh quá", "Trời lạnh quá.", run);

        assertThat(answer).isEqualTo(AnswerResponse.withoutAi("Trời lạnh thì cậu quàng khăn vào nhé."));
        assertThat(model.asked).containsExactly(
                new FakeWorker.Talked("trời lạnh quá", null, List.of(), "20:15, Thứ Tư, 16/12/2026"));
        assertThat(run.modelCalls()).isEqualTo(1);
        assertThat(run.tokensIn()).isEqualTo(2500);
        assertThat(recentTalk.turns())
                .containsExactly(new Turn("trời lạnh quá", "Trời lạnh thì cậu quàng khăn vào nhé."));
    }

    @Test
    void anAnswerFromTheBookIsNeverQuestioned() {
        model.says("TALK", "Cậu nghỉ đi.");

        assertThat(talk.insteadOf(TODAY, "mai tôi học môn nào", null, run)).isSameAs(TODAY);

        recentTalk.add("mệt quá", "Cậu nghỉ một lát đi.");
        AnswerResponse memory = AnswerResponse.of(AiFunction.SEARCH, "tìm", "Qua email.");
        assertThat(talk.insteadOf(memory, "cô Hạnh nhận bài kiểu gì", null, run)).isSameAs(memory);
        assertThat(model.asked).isEmpty();
    }

    /** "Giờ làm sao đây" sau khi than bi diem kem: phieu chon TODAY, ma dua danh sach viec ra thi lac long. */
    @Test
    void inTheMiddleOfATalkAListOfWorkGivesWay() {
        recentTalk.add("hôm nay tôi trượt môn rồi", "Trượt thì học lại, cậu đừng tự trách.");
        model.says("GENERAL", "Cậu xem lại đề, ghi ra chỗ sai rồi hỏi thầy một câu thôi.");

        AnswerResponse answer = talk.insteadOf(TODAY, "giờ làm sao đây", null, run);

        assertThat(answer.text()).isEqualTo("Cậu xem lại đề, ghi ra chỗ sai rồi hỏi thầy một câu thôi.");
        assertThat(answer.fn()).isEqualTo(AiFunction.NONE);
        assertThat(model.asked.getFirst().turns())
                .containsExactly(new Turn("hôm nay tôi trượt môn rồi", "Trượt thì học lại, cậu đừng tự trách."));
    }

    @Test
    void inTheMiddleOfATalkTheListStaysWhenItIsNotTalk() {
        recentTalk.add("mệt quá", "Cậu nghỉ một lát đi.");
        for (String kind : List.of("UNKNOWN", "REQUEST")) {
            model.says(kind, "-");
            assertThat(talk.insteadOf(TODAY, "mấy giờ họp", null, run)).as(kind).isSameAs(TODAY);
        }
    }

    /** Phieu hay dua loi than toi danh sach viec, vi trong do co "hôm nay" hay "khóa luận". */
    @Test
    void aStatementIsTalkEvenWhenTheSlipChoseAList() {
        model.says("TALK", "Lười là do cơ thể cần nghỉ, cậu nằm một lát đi.");

        assertThat(talk.insteadOf(TODAY, "hôm nay tôi lười quá", null, run).text())
                .isEqualTo("Lười là do cơ thể cần nghỉ, cậu nằm một lát đi.");
    }

    @Test
    void namingSomethingKeepsItsList() {
        model.says("GENERAL", "Dự án này mới chỉ là ý tưởng thôi.");

        for (boolean talking : new boolean[] {false, true}) {
            if (talking) {
                recentTalk.add("mệt quá", "Cậu nghỉ một lát đi.");
            }
            assertThat(talk.insteadOf(TODAY, "dự án PIS 2.0", null, run)).as("tro chuyen: %s", talking).isSameAs(TODAY);
        }
        assertThat(talk.insteadOf(TODAY, "chắc mai xin lỗi nó", null, run).text())
                .isEqualTo("Dự án này mới chỉ là ý tưởng thôi.");
    }

    /** Tin khong dau thi loi khuyen con kem chac hon nua: giu danh sach, khong moi nhan lai. */
    @Test
    void adviceForAMessageWithoutMarksNeverReplacesAList() {
        recentTalk.add("mệt quá", "Cậu nghỉ một lát đi.");
        model.says("GENERAL", "Cậu nghỉ mười phút rồi làm tiếp.");

        assertThat(talk.insteadOf(TODAY, "buon ngu ma con bai tap", "Buồn ngủ mà còn bài tập.", run)).isSameAs(TODAY);
    }

    @Test
    void aQuestionAboutWorkNeverReachesTheTalk() {
        model.says("TALK", "Không có gì đâu, cậu cứ nghỉ đi.");

        for (boolean talking : new boolean[] {false, true}) {
            if (talking) {
                recentTalk.add("mệt quá", "Cậu nghỉ một lát đi.");
            }
            for (String question : List.of("còn việc nào trễ không", "mai có bận không")) {
                assertThat(talk.insteadOf(TODAY, question, null, run)).as(question).isSameAs(TODAY);
            }
            assertThat(talk.insteadOf(NOTHING_FOUND, "lịch thứ sáu", null, run)).isSameAs(NOTHING_FOUND);
        }
        assertThat(model.asked).isEmpty();
    }

    /** Ban thuc nghiem tat phan nay: duong di cua cau hoi dung nhu luc do cho khoa luan (H8). */
    @Test
    void theExperimentCopyDoesNotTalk() throws IOException {
        String setting = "app.ai.talk-enabled";

        assertThat(PropertiesLoaderUtils.loadAllProperties("application.properties").getProperty(setting))
                .isEqualTo("true");
        assertThat(PropertiesLoaderUtils.loadAllProperties("application-exp.properties").getProperty(setting))
                .isEqualTo("false");
    }

    @Test
    void switchedOffItNeverAsks() {
        model.says("TALK", "Cậu nghỉ đi.");

        assertThat(talkAnswers(false).insteadOf(NOTHING_FOUND, "trời lạnh quá", null, run)).isSameAs(NOTHING_FOUND);
        assertThat(model.asked).isEmpty();
    }

    // ---- Tung loai ----

    @Test
    void aGeneralQuestionSaysItIsNotFromTheBook() {
        model.says("GENERAL", "Cậu học 25 phút rồi nghỉ 5 phút.");

        AnswerResponse answer = talk.insteadOf(NOTHING_FOUND, "làm sao để tập trung học", null, run);

        assertThat(answer).isEqualTo(AnswerResponse.of(AiFunction.NONE,
                "câu hỏi chung, tôi nói theo hiểu biết của mình chứ không lấy từ sổ",
                "Cậu học 25 phút rồi nghỉ 5 phút."));
    }

    /** 4B doc "mk wifi" khong dau thanh chuyen khac han, nen tin khong dau thi moi chu nhan lai cho chac. */
    @Test
    void aGeneralQuestionWithoutMarksIsAskedForAgain() {
        model.says("GENERAL", "Cậu học 25 phút rồi nghỉ 5 phút.");

        AnswerResponse answer =
                talk.insteadOf(NOTHING_FOUND, "Lam sao de tap trung hoc", "Làm sao để tập trung học?", run);

        assertThat(answer.text()).isEqualTo("Trong sổ không có gì về câu này. Nếu cậu hỏi chuyện chung thì nhắn lại có"
                + " dấu giúp tôi, chữ không dấu tôi hay đọc nhầm.");
        assertThat(answer.fn()).isEqualTo(AiFunction.NONE);
        assertThat(model.asked.getFirst().accented()).isEqualTo("Làm sao để tập trung học?");
        assertThat(recentTalk.turns()).isEmpty();
    }

    @Test
    void aSumHasNoMarksToMiss() {
        model.says("GENERAL", "Bằng 2, thưa cậu.");

        assertThat(talk.insteadOf(NOTHING_FOUND, "1 + 1 = ?", "1 cộng 1 bằng mấy?", run).text())
                .isEqualTo("Bằng 2, thưa cậu.");
    }

    @Test
    void withoutMarksTheRestatedQuestionDecidesWhetherItIsAboutWork() {
        model.says("TALK", "Cậu nghỉ đi.");

        assertThat(talk.insteadOf(NOTHING_FOUND, "con viec nao tre k", "Còn việc nào trễ không?", run))
                .isSameAs(NOTHING_FOUND);
        assertThat(model.asked).isEmpty();
        assertThat(talk.insteadOf(NOTHING_FOUND, "troi lanh qua", null, run).text()).isEqualTo("Cậu nghỉ đi.");
    }

    @Test
    void aRequestItCannotDoSaysSoInsteadOfPretending() {
        model.says("REQUEST", "-");

        AnswerResponse answer = talk.insteadOf(NOTHING_FOUND, "đặt pizza giúp tôi", null, run);

        assertThat(answer).isEqualTo(AnswerResponse.withoutAi("Việc này tôi chưa làm được, thưa cậu.\nTôi chỉ thêm, dời"
                + " và nhắc khi cậu nhắn rõ, ví dụ: thêm lịch họp nhóm 15h thứ Ba, nhắc trước 30 phút."));
        assertThat(recentTalk.turns())
                .containsExactly(new Turn("đặt pizza giúp tôi", "Việc này tôi chưa làm được, thưa cậu."));
    }

    /** "gửi tôi địa chỉ email cô Hạnh" noi kieu nho va, nhung phieu da nhan ra do la mot cau hoi. */
    @Test
    void aQuestionPhrasedLikeARequestStaysAQuestion() {
        model.says("REQUEST", "-");
        AnswerResponse searched = AnswerResponse.of(AiFunction.SEARCH, "tìm", WorkAnswers.UNKNOWN);

        assertThat(talk.insteadOf(searched, "gửi tôi địa chỉ email cô Hạnh", null, run)).isSameAs(searched);
    }

    /** 4B hay coi ca loi ke la loi nho; dap "việc này tôi chưa làm được" thi lac long. */
    @Test
    void aStatementMistakenForARequestIsJustHeard() {
        model.says("REQUEST", "-");

        for (AiFunction chosen : List.of(AiFunction.NONE, AiFunction.SEARCH)) {
            AnswerResponse unknown = AnswerResponse.of(chosen, "tìm", WorkAnswers.UNKNOWN);
            assertThat(talk.insteadOf(unknown, "tối nay tôi ngủ sớm", null, run))
                    .isEqualTo(AnswerResponse.withoutAi("Vâng, tôi nghe đây, thưa cậu."));
            assertThat(talk.insteadOf(unknown, "buổi chụp kỷ yếu tập trung ở đâu", null, run)).isSameAs(unknown);
        }
        assertThat(talk.insteadOf(TODAY, "tuần sau tôi bảo vệ khóa luận", null, run)).isSameAs(TODAY);
    }

    // ---- Loi cua 4B bi soat lai ----

    /** "Bị crush từ chối rồi" ma nhan lai "Không biết" thi buon them; con cau hoi thi noi khong biet moi dung. */
    @Test
    void whenNothingOfTheReplyIsLeftTheButlerListensToAStatementAndAdmitsAQuestion() {
        for (String reply : List.of("Theo sổ tôi ghi, cậu phải xong trước tối nay.", "Tôi sẽ nhắc cậu lúc sáng.")) {
            model.says("TALK", reply);
            assertThat(talk.insteadOf(NOTHING_FOUND, "cô dặn gì ấy nhỉ", null, run)).isSameAs(NOTHING_FOUND);
            assertThat(talk.insteadOf(NOTHING_FOUND, "bị crush từ chối rồi", null, run).text())
                    .isEqualTo("Vâng, tôi nghe đây, thưa cậu.");
            model.says("GENERAL", reply);
            assertThat(talk.insteadOf(NOTHING_FOUND, "nên ngủ bao lâu", null, run)).isSameAs(NOTHING_FOUND);
        }
    }

    /** So duoc nhac lai: trong tin nay, trong luot truoc, gio luc nay va nam PIS ra doi. */
    @Test
    void numbersMustHaveBeenHeard() {
        recentTalk.add("tôi được 9 điểm", "Giỏi quá.");
        model.says("TALK", "Được 9 điểm thì vui rồi. Đã 20 giờ, nghỉ 3 ngày đi. Tôi sinh năm 2026. Cậu mới 31 tuổi.");

        assertThat(talk.insteadOf(NOTHING_FOUND, "tôi muốn nghỉ 3 ngày", null, run).text())
                .isEqualTo("Được 9 điểm thì vui rồi. Đã 20 giờ, nghỉ 3 ngày đi. Tôi sinh năm 2026.");
    }

    /** Phan tra so da xong va dung, chi thieu cau tro chuyen: khong bao loi, nhung nhat ky ghi dung ly do. */
    @Test
    void whenTheModelStopsHalfwayTheBooksAnswerStays() {
        model.failure = new AiUnavailableException(AiOutcome.OFFLINE, "Worker khong noi duoc Ollama");

        assertThat(talk.insteadOf(NOTHING_FOUND, "trời lạnh quá", null, run)).isSameAs(NOTHING_FOUND);
        assertThat(run.outcome()).isEqualTo(AiOutcome.OFFLINE);
        assertThat(run.modelCalls()).isZero();
        assertThat(recentTalk.turns()).isEmpty();
    }

    private TalkAnswers talkAnswers(boolean enabled) {
        AccountTimeZone zone = mock(AccountTimeZone.class);
        when(zone.current()).thenReturn(ZoneId.of("Asia/Ho_Chi_Minh"));
        return new TalkAnswers(model, recentTalk, zone, CLOCK, enabled);
    }
}
