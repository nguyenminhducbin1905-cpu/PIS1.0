package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.telegram.BotAnswer;
import dh13c4.minhduc.backend.telegram.Button;
import dh13c4.minhduc.backend.telegram.Press;
import dh13c4.minhduc.backend.telegram.QuestionAnswers;
import dh13c4.minhduc.backend.today.WorkText;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Hoi AI qua Telegram (SRS TG7): cung {@link ChatService} voi trang Tro ly, nen cung luat, cung gio han va cung cau tra
 * loi; o day chi viet thanh mot tin. Tin nam tren may chu cua Telegram, nen muc "Dựa vào" chi chep nguyen van Memory;
 * task va su kien chi ghi ten.
 */
@Component
class TelegramQuestions implements QuestionAnswers {

    private static final String READ_ONLY = "Qua tin nhắn tôi chưa ghi vào Memory được. Cậu mở trang Trợ lý, nhắn lại"
            + " câu này rồi bấm Lưu giúp tôi.";

    /** Dau cua nut thuoc ban nhap thay doi: "change:SAVE:" va ma ban nhap, vua trong 64 byte. */
    private static final String CHANGE = "change";

    private final ChatService chat;
    private final ChangeDrafts changes;

    TelegramQuestions(ChatService chat, ChangeDrafts changes) {
        this.chat = chat;
        this.changes = changes;
    }

    @Override
    public BotAnswer answer(String question) {
        if (question.length() > ChatRequest.MAX_LENGTH) {
            return new BotAnswer("Câu này dài quá " + ChatRequest.MAX_LENGTH + " ký tự, cậu hỏi ngắn lại giúp tôi.",
                    true, null);
        }
        try {
            List<AnswerResponse> answers = chat.ask(question).answers();
            // Khi nao co nut Hoi Claude, va cho Project nao: cung luat voi trang Tro ly (AskClaude, chat-panel.tsx).
            return new BotAnswer(
                    answers.stream().map(TelegramQuestions::message).collect(Collectors.joining("\n\n")),
                    answers.stream().anyMatch(answer -> answer.fn() != null),
                    answers.stream().map(AnswerResponse::projectId).filter(Objects::nonNull).findFirst().orElse(null),
                    answers.stream().flatMap(answer -> buttons(answer).stream()).toList());
        } catch (AiUnavailableException unavailable) {
            return new BotAnswer(excuse(unavailable.outcome()), true, null);
        }
    }

    @Override
    public Optional<BotAnswer> changed(Press press) {
        String[] parts = press.data().split(":", -1);
        if (parts.length != 3 || !parts[0].equals(CHANGE)) {
            return Optional.empty();
        }
        AnswerResponse answer = changes.press(parts[2], ChangeChoice.Action.valueOf(parts[1]));
        return Optional.of(new BotAnswer(answer.text(), false, null, buttons(answer)));
    }

    /** Nut chon muc thi moi nut mot hang vi chu dai; Luu va Huy thi chung mot hang. */
    private static List<List<Button>> buttons(AnswerResponse answer) {
        if (answer.choices() == null) {
            return List.of();
        }
        List<Button> all = answer.choices().stream()
                .map(choice -> new Button(choice.label(), CHANGE + ":" + choice.action() + ":" + choice.draftId(),
                        choice.action() == ChangeChoice.Action.SAVE))
                .toList();
        return answer.choices().getFirst().action() == ChangeChoice.Action.PICK
                ? all.stream().map(List::of).toList()
                : List.of(all);
    }

    /** Mot phan cua cau tra loi, cung thu tu voi trang Tro ly: "Tôi hiểu", noi dung, roi nguon. */
    private static String message(AnswerResponse answer) {
        if (answer.memoryDraft() != null) {
            return READ_ONLY;
        }
        List<String> lines = new ArrayList<>();
        if (answer.understood() != null) {
            lines.add("Tôi hiểu: " + answer.understood());
        }
        lines.add(answer.text());
        if (answer.sources() != null && !answer.sources().isEmpty()) {
            lines.add("");
            lines.add("Dựa vào:");
            answer.sources().forEach(source -> lines.add(WorkText.BULLET + source(source)));
        }
        return String.join("\n", lines);
    }

    /** Ten loai nguon cung chu voi web (SOURCE_PAGES trong assistant-view.ts). */
    private static String source(SourceResponse source) {
        return switch (source.kind()) {
            case MEMORY -> "Memory: " + source.text();
            case TASK -> "Task: " + title(source.text());
            case EVENT -> "Lịch: " + title(source.text());
        };
    }

    /**
     * Doan chu cua task va su kien la ten, roi ". ", roi dia diem va mo ta (PassageStore). Lay toi dau cham dau tien:
     * ten co dau cham thi bi cat ngan, con dia diem va mo ta thi khong bao gio lot ra.
     */
    private static String title(String passage) {
        return passage.split("\\. ", 2)[0];
    }

    /** Cung chu voi trang Tro ly (ASK_ERRORS_BY_CODE trong assistant-view.ts). */
    private static String excuse(AiOutcome outcome) {
        return switch (outcome) {
            case OFFLINE -> "AI đang nghỉ, thưa cậu. Thường là vì máy bàn đang tắt, hoặc card đồ họa đang nhường cho"
                    + " game. Các lệnh /homnay, /tre, /tuan vẫn dùng được.";
            case TIMEOUT -> "AI trả lời lâu quá nên tôi đã dừng. Cậu thử lại sau ít phút, hoặc dùng các lệnh /homnay,"
                    + " /tre, /tuan.";
            case FAILED, ANSWERED -> "AI gặp lỗi khi đọc câu này. Cậu thử hỏi lại; vẫn lỗi thì xem log của worker.";
        };
    }
}
