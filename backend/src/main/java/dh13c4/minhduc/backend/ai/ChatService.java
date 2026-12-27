package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.project.ProjectResponse;
import dh13c4.minhduc.backend.project.ProjectService;
import dh13c4.minhduc.backend.telegram.TelegramAnswers;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Tra loi mot cau hoi tren trang Tro ly. Lenh, cau xa giao (SRS QG5), loi nho ghi lai mot dieu (H12) va loi nho them,
 * doi, dan (TG9) thi Java tra loi luon, khong hoi AI, nen van dung duoc khi AI nghi. Con lai: 4B dien phieu (H1), Java
 * chay phieu va in ket qua (H2, H4), tra so khong thay gi thi xem chu co dang tro chuyen khong (QG6), roi ghi mot dong
 * nhat ky (H11).
 *
 * <p>Khong mo transaction o day: goi mo hinh mat vai giay, khong duoc giu ket noi CSDL trong luc cho.
 */
@Slf4j
@Service
public class ChatService {

    private final TelegramAnswers quickAnswers;
    private final ChangeDrafts changes;
    private final SlipFiller slips;
    private final WorkAnswers work;
    private final TalkAnswers talk;
    private final ProjectService projectService;
    private final AiLogRepository logs;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;
    private final Duration answerWithin;

    public ChatService(
            TelegramAnswers quickAnswers,
            ChangeDrafts changes,
            SlipFiller slips,
            WorkAnswers work,
            TalkAnswers talk,
            ProjectService projectService,
            AiLogRepository logs,
            AccountTimeZone accountTimeZone,
            Clock clock,
            @Value("${app.ai.answer-within}") Duration answerWithin) {
        this.quickAnswers = quickAnswers;
        this.changes = changes;
        this.slips = slips;
        this.work = work;
        this.talk = talk;
        this.projectService = projectService;
        this.logs = logs;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
        this.answerWithin = answerWithin;
    }

    public ChatResponse ask(String question) {
        return quickAnswers.withoutAi(question).map(AnswerResponse::withoutAi)
                .or(() -> RememberRequest.of(question).map(AnswerResponse::memoryDraft))
                .or(() -> changes.answer(question))
                .map(answer -> new ChatResponse(List.of(answer)))
                .orElseGet(() -> askAi(question));
    }

    private ChatResponse askAi(String question) {
        AiRun run = new AiRun(answerWithin);
        List<ProjectResponse> projects = projectService.list(null);
        LocalDate today = LocalDate.now(clock.withZone(accountTimeZone.current()));
        try {
            Slip slip = slips.fill(question, names(projects), today, run);
            List<AnswerResponse> answers =
                    slip.calls().stream().map(call -> work.answer(call, projects, run)).toList();
            String functions = slip.calls().stream().map(call -> call.fn().name()).collect(Collectors.joining("+"));
            if (answers.size() == 1) {
                AnswerResponse fromTheBook = answers.getFirst();
                AnswerResponse answer = talk.insteadOf(fromTheBook, question, slip.need(), run);
                if (answer != fromTheBook) {
                    answers = List.of(answer);
                    functions += "+TALK";
                }
            }
            save(run, run.outcome(), functions);
            return new ChatResponse(answers);
        } catch (AiUnavailableException unavailable) {
            log.warn("AI khong tra loi duoc: {} ({})", unavailable.outcome(), unavailable.getMessage());
            save(run, unavailable.outcome(), null);
            throw unavailable;
        }
    }

    /** Ten Project theo thu tu tao, dung thu tu cua bo thuc nghiem. Hai Project trung ten thi 4B chi thay mot. */
    private static List<String> names(List<ProjectResponse> projects) {
        return projects.stream()
                .sorted(Comparator.comparing(ProjectResponse::id))
                .map(ProjectResponse::name)
                .distinct()
                .toList();
    }

    private void save(AiRun run, AiOutcome outcome, String functions) {
        AiLog entry = new AiLog();
        entry.setAskedAt(clock.instant());
        entry.setOutcome(outcome);
        entry.setFunctions(functions);
        entry.setModel(run.model());
        entry.setModelCalls(run.modelCalls());
        entry.setTokensIn(run.tokensIn());
        entry.setTokensOut(run.tokensOut());
        entry.setDurationMs(run.elapsedMillis());
        logs.save(entry);
    }
}
