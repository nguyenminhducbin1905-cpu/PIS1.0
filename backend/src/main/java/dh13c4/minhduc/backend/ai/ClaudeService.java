package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.AiWorker.Consulted;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * Nut Hoi Claude (SRS H9): xem truoc, dong y, gui, luu cau tra loi. {@link #send} la duong DUY NHAT toi Claude: no chi
 * gui ban xem truoc ma chu vua dong y, moi ban toi da mot lan, va khong tu thu lai khi loi.
 *
 * <p>Khong mo transaction o day: doi Claude toi ba phut, khong duoc giu ket noi CSDL trong luc cho.
 */
@Slf4j
@Service
@EnableConfigurationProperties(ClaudeSettings.class)
public class ClaudeService {

    private final ClaudeSettings settings;
    private final ClaudeContext context;
    private final ClaudeRequestStore store;
    private final AiWorker worker;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    ClaudeService(
            ClaudeSettings settings,
            ClaudeContext context,
            ClaudeRequestStore store,
            AiWorker worker,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.settings = settings;
        this.context = context;
        this.store = store;
        this.worker = worker;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    boolean enabled() {
        return settings.enabled();
    }

    public ClaudeHistoryResponse history() {
        return new ClaudeHistoryResponse(settings.enabled(), sendsLeft(),
                store.recent().stream().map(ClaudeRequestResponse::from).toList());
    }

    public ClaudeRequestResponse get(Long id) {
        return ClaudeRequestResponse.from(store.find(id));
    }

    /** Dung ban xem truoc va luu lai. Chua gui gi. */
    public ClaudePreviewResponse preview(ClaudePreviewRequest asked) {
        requireEnabled();
        String question = asked.question().strip();
        ClaudeRequest draft = store.replaceDraft(question, context.build(asked, question.length()));
        int tokens = ClaudeContext.tokens(draft.content());
        return new ClaudePreviewResponse(draft.getId(), draft.getContext(), draft.getQuestion(), tokens,
                settings.usd(tokens, settings.maxTokensOut()), sendsLeft());
    }

    /** Chu dong y gui. Bam hai lan tren mot ban thi lan sau khong goi Claude nua, chi tra ve trang thai hien tai. */
    public ClaudeRequestResponse send(Long id, Set<Integer> removedLines) {
        requireEnabled();
        ClaudeRequest draft = store.find(id);
        if (draft.getStatus() == ClaudeStatus.DRAFT) {
            if (draft.getCreatedAt().plus(settings.previewValid()).isBefore(clock.instant())) {
                throw new WorkTransitionException(
                        ConflictCode.CLAUDE_PREVIEW_EXPIRED, "Ban xem truoc da qua " + settings.previewValid());
            }
            if (sendsLeft() == 0) {
                throw new WorkTransitionException(
                        ConflictCode.CLAUDE_DAILY_LIMIT, "Da het " + settings.sendsPerDay() + " luot hom nay");
            }
            String approved = without(draft.getContext(), removedLines);
            if (store.startSending(id, approved)) {
                String content = ClaudeRequest.content(approved, draft.getQuestion());
                Thread.ofVirtual().name("claude-" + id).start(() -> deliver(id, content));
            }
        }
        return get(id);
    }

    public void delete(Long id) {
        store.delete(id);
    }

    private void deliver(Long id, String content) {
        Consumer<ClaudeRequest> outcome;
        try {
            Consulted reply = worker.claude(
                    content, settings.model(), settings.maxTokensOut(), settings.answerWithin());
            outcome = request -> record(request, reply);
        } catch (AiUnavailableException unavailable) {
            log.warn("Hoi Claude, lan {}: {}", id, unavailable.getMessage());
            outcome = request -> fail(request, failure(unavailable.outcome()), null);
        } catch (RuntimeException unexpected) {
            // Chi ghi ten loai loi: thong diep co the chua mot phan cau tra loi (SRS H11).
            log.error("Hoi Claude, lan {}: {}", id, unexpected.getClass().getSimpleName());
            outcome = request -> fail(request, ClaudeFailure.LOST, null);
        }
        store.finish(id, outcome);
    }

    private void record(ClaudeRequest request, Consulted reply) {
        if (reply.failure() != null) {
            fail(request, reply.failure(), reply.detail());
            return;
        }
        request.setModel(settings.model());
        request.setTokensIn(reply.tokensIn());
        request.setTokensOut(reply.tokensOut());
        request.setUsd(settings.usd(reply.tokensIn(), reply.tokensOut()));
        if (reply.answer().isBlank()) {
            fail(request, ClaudeFailure.EMPTY, null);
            return;
        }
        request.setStatus(ClaudeStatus.DONE);
        request.setAnswer(reply.answer());
        request.setAnswerCut(reply.answerCut());
    }

    private static void fail(ClaudeRequest request, ClaudeFailure failure, String detail) {
        request.setStatus(ClaudeStatus.FAILED);
        request.setFailure(failure);
        request.setFailureDetail(detail);
    }

    private static ClaudeFailure failure(AiOutcome outcome) {
        return switch (outcome) {
            case OFFLINE -> ClaudeFailure.WORKER_OFF;
            case TIMEOUT -> ClaudeFailure.TIMEOUT;
            case ANSWERED, FAILED -> ClaudeFailure.LOST;
        };
    }

    private static String without(String context, Set<Integer> removedLines) {
        String[] lines = context.split("\n", -1);
        return IntStream.range(0, lines.length)
                .filter(line -> !removedLines.contains(line))
                .mapToObj(line -> lines[line])
                .collect(Collectors.joining("\n"));
    }

    /** So luot con lai hom nay, theo mui gio cua chu. */
    int sendsLeft() {
        ZoneId zone = accountTimeZone.current();
        LocalDate today = LocalDate.now(clock.withZone(zone));
        return (int) Math.max(0, settings.sendsPerDay() - store.sentSince(EventTimes.startOfDay(today, zone)));
    }

    private void requireEnabled() {
        if (!settings.enabled()) {
            throw new WorkTransitionException(ConflictCode.CLAUDE_DISABLED, "Hoi Claude dang tat (APP_CLAUDE_ENABLED)");
        }
    }
}
