package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.ai.AiWorker.Routed;
import dh13c4.minhduc.backend.ai.AiWorker.RoutedCall;
import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Cach dien phieu (SRS H1, H3): phan nao cua 4B, phan nao cua Java, va khi nao hai y duoc ghep lai. */
class SlipFillerTest {

    /** Thu Tu, moc cua bo thuc nghiem. */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);
    private static final List<String> PROJECTS = List.of("Nhà trọ", "Khóa luận");

    private final Map<String, List<RoutedCall>> slips = new HashMap<>();
    private final List<String> asked = new ArrayList<>();
    private final SlipFiller filler = new SlipFiller(new AiWorker("http://khong-goi") {
        @Override
        Routed route(String question, List<String> projects, Duration within) {
            asked.add(question);
            return new Routed(
                    slips.getOrDefault(question, List.of(call("NONE"))), "Viết lại: " + question, "mo-hinh-gia", 1000, 20);
        }
    });

    @Test
    void javaSpellsOutShortFormsAndReadsTheDates() {
        slips.put("tuần này nhà trọ có gì không", List.of(call("AGENDA", "Nhà trọ")));

        assertThat(fill("tuần này nhà trọ có gì k")).containsExactly(new SlipCall(
                AiFunction.AGENDA, "Nhà trọ", null, span("2026-12-14", "2026-12-20"), null));
    }

    @Test
    void statsReadsWeekdaysBackwards() {
        slips.put("thứ Hai xong mấy việc", List.of(call("STATS")));
        slips.put("thứ Hai có lịch gì", List.of(call("AGENDA")));

        assertThat(fill("thứ Hai xong mấy việc").getFirst().time()).isEqualTo(span("2026-12-14", "2026-12-14"));
        assertThat(fill("thứ Hai có lịch gì").getFirst().time()).isEqualTo(span("2026-12-21", "2026-12-21"));
    }

    @Test
    void aQuestionWithoutDatesLeavesTheTimeOpen() {
        slips.put("sắp tới có gì", List.of(call("AGENDA")));

        assertThat(fill("sắp tới có gì")).containsExactly(new SlipCall(AiFunction.AGENDA, null, null, null, null));
    }

    @Test
    void todayForAnotherDayBecomesTheAgendaOfThatDay() {
        slips.put("mai mình học gì", List.of(call("TODAY")));
        slips.put("hôm nay làm gì", List.of(call("TODAY")));

        assertThat(fill("mai mình học gì")).containsExactly(
                new SlipCall(AiFunction.AGENDA, null, null, span("2026-12-17", "2026-12-17"), null));
        assertThat(fill("hôm nay làm gì")).containsExactly(new SlipCall(AiFunction.TODAY, null, null, null, null));
    }

    @Test
    void twoTopicsAreAskedSeparatelyAndJoined() {
        slips.put("mai có lịch gì", List.of(call("AGENDA")));
        slips.put("cô Hạnh dặn gì", List.of(search("lời dặn của cô Hạnh")));

        assertThat(fill("mai có lịch gì, cô Hạnh dặn gì")).containsExactly(
                new SlipCall(AiFunction.AGENDA, null, null, span("2026-12-17", "2026-12-17"), null),
                new SlipCall(AiFunction.SEARCH, null, "lời dặn của cô Hạnh", null, "cô Hạnh dặn gì"));
        assertThat(asked).containsExactly("mai có lịch gì", "cô Hạnh dặn gì");
    }

    /** "Voi" khong chac noi hai y nen Java khong cat; 4B tu tach duoc thi tu khoa moi la phan duoc hoi. */
    @Test
    void twoTopicsJavaCannotSplitAreAnsweredByKeyword() {
        String question = "cho mình xem lịch ngày mai với cỡ áo của Vy";
        slips.put(question, List.of(call("AGENDA"), search("áo của Vy cỡ mấy")));

        assertThat(fill(question)).containsExactly(
                new SlipCall(AiFunction.AGENDA, null, null, span("2026-12-17", "2026-12-17"), null),
                new SlipCall(AiFunction.SEARCH, null, "áo của Vy cỡ mấy", null, "áo của Vy cỡ mấy"));
        assertThat(asked).containsExactly(question);
    }

    @Test
    void oneTopicIsAnsweredTheWayItWasAsked() {
        slips.put("mua áo cho Vy lấy size nào", List.of(search("áo của Vy cỡ mấy")));

        assertThat(fill("mua áo cho Vy lấy size nào")).containsExactly(
                new SlipCall(AiFunction.SEARCH, null, "áo của Vy cỡ mấy", null, "mua áo cho Vy lấy size nào"));
    }

    @Test
    void twoHalvesOfOneTopicFallBackToTheWholeQuestion() {
        slips.put("mai họp với ai", List.of(call("AGENDA")));
        slips.put("cuộc họp đó lúc mấy giờ", List.of(call("AGENDA")));
        slips.put("mai họp với ai, cuộc họp đó lúc mấy giờ", List.of(call("AGENDA")));

        assertThat(fill("mai họp với ai, cuộc họp đó lúc mấy giờ")).containsExactly(
                new SlipCall(AiFunction.AGENDA, null, null, span("2026-12-17", "2026-12-17"), null));
        assertThat(asked).containsExactly(
                "mai họp với ai", "cuộc họp đó lúc mấy giờ", "mai họp với ai, cuộc họp đó lúc mấy giờ");
    }

    @Test
    void aHalfNobodyUnderstandsFallsBackToTheWholeQuestion() {
        slips.put("cô Hạnh dặn gì", List.of(search("lời dặn của cô Hạnh")));
        slips.put("vàng hôm nay bao nhiêu", List.of(call("NONE")));
        slips.put("cô Hạnh dặn gì, vàng hôm nay bao nhiêu", List.of(search("lời dặn của cô Hạnh")));

        assertThat(fill("cô Hạnh dặn gì, vàng hôm nay bao nhiêu")).extracting(SlipCall::fn)
                .containsExactly(AiFunction.SEARCH);
        assertThat(asked).hasSize(3);
    }

    @Test
    void aHalfThatNeedsTwoCallsFallsBackToTheWholeQuestion() {
        slips.put("mai có lịch gì", List.of(call("AGENDA")));
        slips.put("cô Hạnh dặn gì", List.of(search("lời dặn của cô Hạnh"), call("TODAY")));
        slips.put("mai có lịch gì, cô Hạnh dặn gì", List.of(call("AGENDA"), search("lời dặn của cô Hạnh")));

        assertThat(fill("mai có lịch gì, cô Hạnh dặn gì")).extracting(SlipCall::fn)
                .containsExactly(AiFunction.AGENDA, AiFunction.SEARCH);
        assertThat(asked).hasSize(3);
    }

    @Test
    void twoTimedCallsTakeTheDatesInOrder() {
        slips.put("tuần trước xong mấy việc và tuần sau có gì", List.of(call("STATS"), call("AGENDA")));

        // Cat ra hai y nhung khong co SEARCH nen dung phieu cua ca cau.
        assertThat(fill("tuần trước xong mấy việc và tuần sau có gì")).extracting(SlipCall::time)
                .containsExactly(span("2026-12-07", "2026-12-13"), span("2026-12-21", "2026-12-27"));
    }

    @Test
    void aSlipOutOfShapeIsNone() {
        slips.put("a", List.of());
        slips.put("b", List.of(call("DELETE")));
        slips.put("c", List.of(call("TASKS", "Dự án không có")));
        slips.put("d", List.of(call("TODAY"), call("TODAY"), call("TODAY")));
        slips.put("e", List.of(call("TODAY"), call(null)));
        slips.put("f", List.of(search(" ")));

        for (String question : List.of("a", "b", "c", "d", "e", "f")) {
            assertThat(fill(question)).as(question).containsExactly(SlipCall.NONE);
        }
    }

    @Test
    void fieldsAFunctionDoesNotUseAreDropped() {
        slips.put("việc nào trễ", List.of(new RoutedCall("TODAY", "Nhà trọ", "việc trễ")));

        assertThat(fill("việc nào trễ")).containsExactly(new SlipCall(AiFunction.TODAY, null, null, null, null));
    }

    @Test
    void everyModelCallCountsTowardsTheRun() {
        AiRun run = new AiRun(Duration.ofSeconds(20));

        filler.fill("mai họp với ai, cuộc họp đó lúc mấy giờ", PROJECTS, TODAY, run);

        assertThat(run.modelCalls()).isEqualTo(3);
        assertThat(run.tokensIn()).isEqualTo(3000);
        assertThat(run.tokensOut()).isEqualTo(60);
        assertThat(run.model()).isEqualTo("mo-hinh-gia");
    }

    @Test
    void nothingIsAskedOnceTheTimeIsUp() {
        assertThatThrownBy(() -> filler.fill("mai có gì", PROJECTS, TODAY, new AiRun(Duration.ZERO)))
                .isInstanceOfSatisfying(AiUnavailableException.class,
                        error -> assertThat(error.outcome()).isEqualTo(AiOutcome.TIMEOUT));
        assertThat(asked).isEmpty();
    }

    private List<SlipCall> fill(String question) {
        return slip(question).calls();
    }

    private Slip slip(String question) {
        return filler.fill(question, PROJECTS, TODAY, new AiRun(Duration.ofSeconds(20)));
    }

    private static RoutedCall call(String fn) {
        return new RoutedCall(fn, null, null);
    }

    private static RoutedCall call(String fn, String project) {
        return new RoutedCall(fn, project, null);
    }

    private static RoutedCall search(String keyword) {
        return new RoutedCall("SEARCH", null, keyword);
    }

    private static DateSpan span(String from, String to) {
        return new DateSpan(LocalDate.parse(from), LocalDate.parse(to));
    }
}
