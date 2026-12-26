package dh13c4.minhduc.backend.ai;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Cac buoc doc, ghi bang ai.claude_request (SRS H9), moi buoc mot transaction ngan. Goi Claude nam ngoai lop nay. */
@Component
class ClaudeRequestStore {

    /** Lan gui dai hon muc nay ma chua co ket cuc thi coi la mat: worker hay app da dung giua chung. */
    private static final Duration LOST_AFTER = Duration.ofMinutes(5);

    private final ClaudeRequestRepository requests;
    private final Clock clock;

    ClaudeRequestStore(ClaudeRequestRepository requests, Clock clock) {
        this.requests = requests;
        this.clock = clock;
    }

    /** Tao ban xem truoc moi thi ban cu mat, nen khong con ban cu nao de gui nham. */
    @Transactional
    public ClaudeRequest replaceDraft(String question, String context) {
        requests.deleteByStatus(ClaudeStatus.DRAFT);
        ClaudeRequest draft = new ClaudeRequest();
        draft.setQuestion(question);
        draft.setContext(context);
        draft.setStatus(ClaudeStatus.DRAFT);
        draft.setCreatedAt(clock.instant());
        return requests.save(draft);
    }

    /** true: ban nay la cua lan bam nay, duoc goi Claude. false: mot lan bam khac da gui no roi. */
    @Transactional
    public boolean startSending(Long id, String context) {
        return requests.startSending(id, context, clock.instant()) == 1;
    }

    /** Ghi ket cuc cua lan dang gui. Dong da bi xoa, hay da bi coi la mat, thi thoi. */
    @Transactional
    public void finish(Long id, Consumer<ClaudeRequest> outcome) {
        requests.findById(id)
                .filter(request -> request.getStatus() == ClaudeStatus.SENDING)
                .ifPresent(request -> {
                    outcome.accept(request);
                    request.setFinishedAt(clock.instant());
                });
    }

    @Transactional
    public ClaudeRequest find(Long id) {
        closeLost();
        return requests.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay lan hoi Claude " + id));
    }

    /** Cac lan da gui gan day, moi nhat truoc. */
    @Transactional
    public List<ClaudeRequest> recent() {
        closeLost();
        return requests.findTop20BySentAtIsNotNullOrderBySentAtDescIdDesc();
    }

    @Transactional(readOnly = true)
    public long sentSince(Instant from) {
        return requests.countBySentAtGreaterThanEqual(from);
    }

    @Transactional
    public void delete(Long id) {
        requests.delete(find(id));
    }

    private void closeLost() {
        Instant now = clock.instant();
        requests.closeLost(now.minus(LOST_AFTER), now);
    }
}
