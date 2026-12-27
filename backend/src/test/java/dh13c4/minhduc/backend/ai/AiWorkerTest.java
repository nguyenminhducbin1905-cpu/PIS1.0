package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dh13c4.minhduc.backend.ai.AiWorker.Consulted;
import dh13c4.minhduc.backend.ai.AiWorker.Routed;
import dh13c4.minhduc.backend.ai.AiWorker.RoutedCall;
import dh13c4.minhduc.backend.ai.AiWorker.Talked;
import dh13c4.minhduc.backend.ai.AiWorker.Written;
import dh13c4.minhduc.backend.telegram.RecentTalk.Turn;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Loi goi tu Java sang worker (SRS H7, H10): gui gi, va moi kieu hong doi thanh ket cuc nao. */
class AiWorkerTest {

    private static final Duration WITHIN = Duration.ofSeconds(5);

    private FakeWorker server;
    private AiWorker worker;

    @BeforeEach
    void start() throws IOException {
        server = new FakeWorker();
        worker = new AiWorker(server.baseUrl());
    }

    @AfterEach
    void stop() {
        server.close();
    }

    @Test
    void sendsOnlyTheQuestionTheProjectNamesAndTheTimeLeft() {
        server.slip("mai có gì", "[{\"fn\":\"AGENDA\",\"project\":\"Nhà trọ\",\"keyword\":null}]");

        Routed reply = worker.route("mai có gì", List.of("Nhà trọ", "Khóa luận"), WITHIN);

        assertThat(reply).isEqualTo(
                new Routed(List.of(new RoutedCall("AGENDA", "Nhà trọ", null)), null, "mo-hinh-gia", 1000, 20));
        assertThat(server.asked()).containsExactly(new FakeWorker.Asked(
                "/internal/route", "mai có gì", List.of("Nhà trọ", "Khóa luận"), null, 5.0, null));
    }

    @Test
    void theSlipBringsBackTheQuestionWithItsMarks() {
        server.need("mai co gi", "Mai có gì?");

        assertThat(worker.route("mai co gi", List.of(), WITHIN).need()).isEqualTo("Mai có gì?");
    }

    /** Khong dua dieu gi tu so: 4B chi thay tin, may luot vua noi va gio (SRS QG6). */
    @Test
    void sendsOnlyWhatWasSaidWhenTalking() {
        server.talk("met qua", "TALK", "Cậu nghỉ chút đi.");
        List<Turn> turns = List.of(new Turn("chào", "Chào cậu chủ."));

        Talked reply = worker.talk("met qua", "Mệt quá.", turns, "20:15, Thứ Tư, 16/12/2026", WITHIN);

        assertThat(reply).isEqualTo(new Talked("TALK", "Cậu nghỉ chút đi.", "mo-hinh-gia", 1000, 20));
        assertThat(server.talked()).containsExactly(
                new FakeWorker.Talked("met qua", "Mệt quá.", turns, "20:15, Thứ Tư, 16/12/2026"));
        assertThat(server.asked()).containsExactly(
                new FakeWorker.Asked("/internal/talk", null, null, null, 5.0, null));
    }

    @Test
    void sendsOnlyTheChosenPassagesWhenAskingForAnAnswer() {
        server.answer("cô nhận bài kiểu gì", "Qua email.");

        Written reply = worker.answer(
                "cô nhận bài kiểu gì", List.of("Đoạn một.", "Đoạn hai."), "Thứ Tư, 16/12/2026", WITHIN);

        assertThat(reply).isEqualTo(new Written("Qua email.", "mo-hinh-gia", 1000, 20));
        assertThat(server.asked()).containsExactly(new FakeWorker.Asked("/internal/answer", "cô nhận bài kiểu gì",
                List.of("Đoạn một.", "Đoạn hai."), "Thứ Tư, 16/12/2026", 5.0, null));
    }

    @Test
    void vectorsComeBackInTheOrderOfTheTexts() {
        server.similarity("gần", 0.6);

        List<float[]> vectors = worker.embed(List.of("gần", "xa"), WITHIN);

        assertThat(vectors).hasSize(2).allSatisfy(vector -> assertThat(vector).hasSize(1024));
        assertThat(vectors.get(0)).startsWith(0.6f, 0.8f);
        assertThat(vectors.get(1)).startsWith(0f, 1f);
        assertThat(server.asked()).containsExactly(new FakeWorker.Asked(
                "/internal/embeddings", null, List.of("gần", "xa"), null, 5.0, null));
    }

    @Test
    void claudeGetsTheApprovedTextAndNothingElse() {
        server.claude("""
                {"answer":"Làm A trước.","answerCut":true,"tokensIn":12,"tokensOut":34,"failure":null,"detail":null}""");

        Consulted reply = worker.claude("Hôm nay: …\n\nNên làm gì trước?", "claude-zz", 8000, WITHIN);

        assertThat(reply).isEqualTo(new Consulted("Làm A trước.", true, 12, 34, null, null));
        assertThat(server.consulted()).containsExactly(
                new FakeWorker.Consulted("Hôm nay: …\n\nNên làm gì trước?", "claude-zz", 8000, 5.0));
        assertThat(server.asked()).isEmpty();
    }

    /** Khac voi worker dang tat: da noi duoc roi moi dut, nen viec do co the da ton tien (SRS H9). */
    @Test
    void aWorkerThatDiesHalfwayIsAFailureNotOffline() {
        server.claude(null);

        AiUnavailableException failure = catchThrowableOfType(
                AiUnavailableException.class, () -> worker.claude("zz", "claude-zz", 8000, WITHIN));

        assertThat(failure.outcome()).isEqualTo(AiOutcome.FAILED);
    }

    @ParameterizedTest
    @CsvSource({"503, OFFLINE", "504, TIMEOUT", "502, FAILED", "500, FAILED", "422, FAILED"})
    void everyErrorOfTheWorkerHasAnOutcome(int status, AiOutcome outcome) {
        server.failWith(status);

        assertThat(failure(WITHIN).outcome()).isEqualTo(outcome);
    }

    @Test
    void aWorkerThatIsNotRunningIsOffline() {
        server.close();

        AiUnavailableException failure = failure(WITHIN);

        assertThat(failure.outcome()).isEqualTo(AiOutcome.OFFLINE);
        assertThat(failure.code()).isEqualTo("AI_OFFLINE");
    }

    @Test
    void aSilentWorkerIsATimeout() {
        server.delay(Duration.ofSeconds(5));

        assertThat(failure(Duration.ofMillis(100)).outcome()).isEqualTo(AiOutcome.TIMEOUT);
    }

    private AiUnavailableException failure(Duration within) {
        return catchThrowableOfType(
                AiUnavailableException.class, () -> worker.route("mai có gì", List.of(), within));
    }
}
