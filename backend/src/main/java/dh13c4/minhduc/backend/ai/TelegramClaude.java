package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.project.ProjectService;
import dh13c4.minhduc.backend.reminder.SendResult;
import dh13c4.minhduc.backend.telegram.BotAnswer;
import dh13c4.minhduc.backend.telegram.Button;
import dh13c4.minhduc.backend.telegram.ClaudeButtons;
import dh13c4.minhduc.backend.telegram.FoldedText;
import dh13c4.minhduc.backend.telegram.Press;
import dh13c4.minhduc.backend.telegram.TelegramGroup;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Hoi Claude ngay trong nhom Telegram (SRS TG8): PIS dang ban xem truoc, chu bam dong y, roi bot Claude dang cau tra
 * loi. Di qua {@link ClaudeService} nhu trang Tro ly, nen cung luat H9: cung tran moi ngay, moi lan dong y goi Claude
 * nhieu nhat mot lan, va cau tra loi luon duoc giu lai tren web.
 *
 * <p>Ban xem truoc nam tren may chu cua Telegram, nen o day chi mo duoc viec va lich. Mo ta, ly do doi han, dia diem va
 * Memory thi phai mo tren trang Tro ly.
 */
@Slf4j
@Component
class TelegramClaude implements ClaudeButtons {

    /** Nhip xem Claude tra loi chua. */
    private static final Duration STEP = Duration.ofMillis(500);
    /** "Dang go" tu tat sau 5 giay, nen cu may nhip lai bao mot lan. */
    private static final int TYPING_EVERY = 8;
    /** Mang chap chon thi dang lai may lan, cach nhau bao lau. Dang trung khong mat tien. */
    private static final int TRIES = 3;
    private static final Duration AGAIN_AFTER = Duration.ofSeconds(2);

    private static final String GONE = "Bản xem trước này không còn. Cậu bấm Hỏi Claude dưới câu trả lời để xem lại.";

    /** Loai du lieu dang mo trong ban xem truoc, viet gon vao nut: "101" la viec chua xong va lich. */
    record Opened(boolean openTasks, boolean finishedTasks, boolean calendar) {

        /** Cung luat voi trang Tro ly (startingInput, claude-view.ts): chi mo viec cua Project vua noi toi. */
        static Opened atFirst(Long projectId) {
            return new Opened(projectId != null, false, false);
        }

        static Opened of(String bits) {
            return new Opened(bits.charAt(0) == '1', bits.charAt(1) == '1', bits.charAt(2) == '1');
        }

        private String bits() {
            return (openTasks ? "1" : "0") + (finishedTasks ? "1" : "0") + (calendar ? "1" : "0");
        }
    }

    private final ClaudeService claude;
    private final ProjectService projects;
    private final TelegramGroup group;

    TelegramClaude(ClaudeService claude, ProjectService projects, TelegramGroup group) {
        this.claude = claude;
        this.projects = projects;
        this.group = group;
    }

    @Override
    public List<List<Button>> under(String question, BotAnswer answer) {
        return claude.enabled() && answer.fromAi() && fits(question)
                ? List.of(List.of(new Button("Hỏi Claude", "ask:" + orEmpty(answer.projectId()))))
                : List.of();
    }

    @Override
    public String pressed(Press press) {
        String[] parts = press.data().split(":", -1);
        return orWhyNot(() -> switch (parts[0]) {
            case "ask" -> ask(press, project(parts[1]));
            case "open" -> reopen(press, Long.parseLong(parts[1]), Opened.of(parts[2]), project(parts[3]));
            case "send" -> send(press, Long.parseLong(parts[1]));
            case "cancel" -> cancel(press, Long.parseLong(parts[1]));
            default -> null;
        });
    }

    @Override
    public String called(String question, long messageId) {
        return orWhyNot(() -> ask(question, null, messageId));
    }

    private static String orWhyNot(Supplier<String> action) {
        try {
            return action.get();
        } catch (WorkTransitionException refused) {
            return switch (refused.code()) {
                case CLAUDE_DISABLED -> "Nút Hỏi Claude đang tắt trên máy chủ này.";
                case CLAUDE_DAILY_LIMIT -> "Hôm nay đã hết lượt hỏi Claude. Mai cậu hỏi tiếp.";
                case CLAUDE_PREVIEW_EXPIRED -> "Bản xem trước đã để quá 15 phút, dữ liệu có thể đã đổi. Cậu bấm Hỏi"
                        + " Claude dưới câu trả lời để xem lại.";
                default -> throw refused;
            };
        } catch (ResponseStatusException gone) {
            return GONE;
        }
    }

    // ---- Xem truoc ----

    private String ask(Press press, Long projectId) {
        // Chu co the da xoa cau hoi, hoac da sua no thanh cau dai hon.
        if (press.question() == null || !fits(press.question())) {
            return "Tôi không lấy lại được câu hỏi đó. Cậu nhắn lại câu đó giúp tôi, tối đa 2.000 ký tự.";
        }
        return ask(press.question(), projectId, press.replyTo());
    }

    private String ask(String question, Long projectId, long messageId) {
        if (!fits(question)) {
            return "Câu hỏi cho Claude dài quá 2.000 ký tự, cậu nhắn ngắn lại giúp tôi.";
        }
        Opened opened = Opened.atFirst(projectId);
        ClaudePreviewResponse preview = preview(question, projectId, opened);
        return told(group.show(messageId, describe(preview, opened, projectId),
                choices(preview, opened, projectId)));
    }

    private String reopen(Press press, long draft, Opened opened, Long projectId) {
        ClaudeRequestResponse old = claude.get(draft);
        if (old.status() != ClaudeStatus.DRAFT) {
            return GONE;
        }
        ClaudePreviewResponse preview = preview(old.question(), projectId, opened);
        return told(group.change(press, describe(preview, opened, projectId), choices(preview, opened, projectId)));
    }

    private ClaudePreviewResponse preview(String question, Long projectId, Opened opened) {
        return claude.preview(new ClaudePreviewRequest(question, projectId,
                opened.openTasks(), opened.finishedTasks(), opened.calendar(), false, false, false, List.of()));
    }

    private FoldedText describe(ClaudePreviewResponse preview, Opened opened, Long projectId) {
        return TelegramClaudeText.preview(preview, opened, projectId == null ? null : projects.get(projectId).name());
    }

    /** Moi nut mang san ket qua se co, nen bam hai lan van ra mot ket qua. */
    private static List<List<Button>> choices(ClaudePreviewResponse preview, Opened now, Long projectId) {
        String draft = preview.id() + ":";
        String project = ":" + orEmpty(projectId);
        Opened tasks = new Opened(!now.openTasks(), now.finishedTasks(), now.calendar());
        Opened finished = new Opened(now.openTasks(), !now.finishedTasks(), now.calendar());
        Opened calendar = new Opened(now.openTasks(), now.finishedTasks(), !now.calendar());
        Button cancel = new Button("Hủy", "cancel:" + preview.id());
        return List.of(
                List.of(box(now.openTasks(), "Việc chưa xong", "open:" + draft + tasks.bits() + project),
                        box(now.finishedTasks(), "Việc đã xong", "open:" + draft + finished.bits() + project)),
                List.of(box(now.calendar(), "Lịch sắp tới", "open:" + draft + calendar.bits() + project)),
                preview.sendsLeft() == 0
                        ? List.of(cancel)
                        : List.of(new Button("Gửi cho Claude", "send:" + preview.id(), true), cancel));
    }

    private static Button box(boolean ticked, String text, String data) {
        return new Button((ticked ? "☑ " : "☐ ") + text, data);
    }

    private String cancel(Press press, long draft) {
        if (claude.get(draft).status() != ClaudeStatus.DRAFT) {
            return GONE;
        }
        claude.delete(draft);
        return told(group.change(press, FoldedText.line("Đã hủy, Claude không nhận được gì."), List.of()));
    }

    private static String told(SendResult shown) {
        return shown.isDelivered() ? null : "Tôi chưa nhắn được vào nhóm. Cậu bấm lại giúp tôi.";
    }

    // ---- Gui va tra loi ----

    private String send(Press press, long draft) {
        if (claude.get(draft).status() != ClaudeStatus.DRAFT) {
            return "Bản này đã gửi rồi.";
        }
        // Bot Claude khong noi duoc trong nhom thi dung lai truoc khi mat tien.
        if (!group.claudeTyping().isDelivered()) {
            return "Bot Claude chưa nhắn được vào nhóm nên tôi chưa gửi gì. Cậu xem bot Claude đã ở trong nhóm chưa,"
                    + " rồi bấm lại.";
        }
        ClaudeRequestResponse sent = claude.send(draft, Set.of());
        int sendsLeft = claude.sendsLeft();
        group.change(press, TelegramClaudeText.sending(sent), List.of());
        Thread.ofVirtual().name("claude-telegram-" + draft).start(() -> follow(press, draft, sendsLeft));
        return null;
    }

    /** Cho o luong rieng: trong luc Claude viet, bot van tra loi cac tin khac. */
    private void follow(Press press, long id, int sendsLeft) {
        try {
            ClaudeRequestResponse request = claude.get(id);
            for (int step = 1; request.status() == ClaudeStatus.SENDING; step++) {
                Thread.sleep(STEP);
                if (step % TYPING_EVERY == 0) {
                    group.claudeTyping();
                }
                request = claude.get(id);
            }
            ClaudeRequestResponse end = request;
            boolean posted = end.answer() != null && posted(() -> group.claudeSays(press.replyTo(), end.answer()));
            posted(() -> group.change(press, TelegramClaudeText.finished(end, posted, sendsLeft), List.of()));
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException error) {
            // Vi du chu vua xoa lan hoi nay tren web. Chi ghi ten loai loi: thong diep co the chua cau tra loi (H11).
            log.warn("Khong theo doi tiep duoc lan hoi Claude {}: {}", id, error.getClass().getSimpleName());
        }
    }

    private static boolean posted(Supplier<SendResult> attempt) throws InterruptedException {
        for (int tried = 1; ; tried++) {
            SendResult result = attempt.get();
            if (result.isDelivered()) {
                return true;
            }
            log.warn("Chua dang duoc ket qua hoi Claude vao nhom: {}", result.detail());
            if (tried == TRIES) {
                return false;
            }
            Thread.sleep(result.retryAfter() == null ? AGAIN_AFTER : result.retryAfter());
        }
    }

    // ---- Dung chung ----

    private static boolean fits(String question) {
        return question.length() <= ClaudePreviewRequest.MAX_QUESTION;
    }

    private static Long project(String part) {
        return part.isEmpty() ? null : Long.valueOf(part);
    }

    private static String orEmpty(Long value) {
        return value == null ? "" : value.toString();
    }
}
