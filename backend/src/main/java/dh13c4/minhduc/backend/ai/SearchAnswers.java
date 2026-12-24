package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.AiWorker.Written;
import dh13c4.minhduc.backend.today.WorkText;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Tra loi ham SEARCH (SRS H5, H6): tim cac doan dang doc nhat trong Memory, task va su kien, roi nho 4B tra loi chi
 * bang cac doan do. Doan gan nhat con duoi nguong thi noi khong biet luon, khong hoi 4B.
 */
@Slf4j
@Component
class SearchAnswers {

    private static final String UNWRITTEN =
            "AI chưa kịp viết câu trả lời, thưa cậu. Đây là những đoạn gần câu hỏi nhất mà tôi tìm được.";

    private final PassageStore passages;
    private final AiWorker worker;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;
    private final Set<PassageKind> searchIn;
    private final double minSimilarity;

    /**
     * @param searchIn cac nguon duoc tim: du ca ba, hoac bo MEMORY khi do cau hinh C2 cua thuc nghiem (SRS H8)
     * @param minSimilarity nguong do giong, chon tren cau luyen (experiment/README.md)
     */
    SearchAnswers(
            PassageStore passages,
            AiWorker worker,
            AccountTimeZone accountTimeZone,
            Clock clock,
            @Value("${app.ai.search-in}") Set<PassageKind> searchIn,
            @Value("${app.ai.min-similarity}") double minSimilarity) {
        this.passages = passages;
        this.worker = worker;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
        this.searchIn = searchIn;
        this.minSimilarity = minSimilarity;
    }

    AnswerResponse answer(SlipCall call, AiRun run) {
        float[] query = worker.embed(List.of(call.keyword()), run.remaining()).getFirst();
        List<Passage> all = passages.all(searchIn, query);
        List<Passage> best = PassageRanking.best(call.keyword(), all);
        if (!worthAsking(all, best)) {
            return found(call, WorkAnswers.UNKNOWN, List.of());
        }
        LocalDate today = LocalDate.now(clock.withZone(accountTimeZone.current()));
        Written reply;
        try {
            reply = worker.answer(call.question(), best.stream().map(Passage::content).toList(),
                    WorkText.day(today), run.remaining());
        } catch (AiUnavailableException unavailable) {
            // Tim xong roi moi hong (H7): de chu tu doc cac doan con hon bat hoi lai tu dau.
            log.warn("Da tim duoc doan, 4B khong viet duoc: {} ({})", unavailable.outcome(), unavailable.getMessage());
            run.unfinished(unavailable.outcome());
            return found(call, UNWRITTEN, best);
        }
        run.add(reply.model(), reply.tokensIn(), reply.tokensOut());
        String said = reply.answer().strip();
        // Khong doan nao co dieu duoc hoi thi loi nhac bao 4B viet dung cau UNKNOWN (WorkerPromptTest).
        return said.isEmpty() || said.startsWith(WorkAnswers.UNKNOWN)
                ? found(call, WorkAnswers.UNKNOWN, List.of())
                : found(call, said, PassageRanking.usedIn(said, call.question(), best));
    }

    /** Co doan du gan nghia thi moi hoi 4B. Doan vua luu chua kip co vector thi chua biet, nen cu de 4B doc. */
    private boolean worthAsking(List<Passage> all, List<Passage> best) {
        return best.stream().anyMatch(passage -> passage.similarity() == null)
                || all.stream()
                        .anyMatch(passage -> passage.similarity() != null && passage.similarity() >= minSimilarity);
    }

    private static AnswerResponse found(SlipCall call, String text, List<Passage> used) {
        return new AnswerResponse("tìm \"" + call.keyword() + "\" trong Memory, việc và lịch", AiFunction.SEARCH, null,
                null, null, null, text, used.stream().map(SourceResponse::from).toList(), null);
    }
}
