package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.TelegramClaude.Opened;
import dh13c4.minhduc.backend.telegram.FoldedText;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Chu cua cac tin PIS dang khi hoi Claude trong nhom (SRS TG8), lop thuan. */
final class TelegramClaudeText {

    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");
    private static final String SENT = "Xem đúng những gì đã gửi";

    private TelegramClaudeText() {
    }

    /** @param project ten Project dang xem; null la moi Project */
    static FoldedText preview(ClaudePreviewResponse preview, Opened opened, String project) {
        String of = project == null ? " của mọi Project" : " của " + project;
        List<String> parts = new ArrayList<>();
        if (opened.openTasks()) {
            parts.add("việc chưa xong" + of);
        }
        if (opened.finishedTasks()) {
            parts.add("việc đã xong trong " + ClaudeContext.FINISHED_DAYS + " ngày qua" + of);
        }
        if (opened.calendar()) {
            parts.add("lịch sắp tới");
        }
        String limit = preview.sendsLeft() == 0
                ? "Hôm nay đã hết lượt hỏi Claude. Mai cậu hỏi tiếp."
                : "Hôm nay còn " + preview.sendsLeft() + " lượt.";
        return new FoldedText(
                List.of("Cậu xem bản sẽ gửi cho Claude",
                        "Câu hỏi: " + preview.question(),
                        "Kèm theo: " + (parts.isEmpty() ? "chỉ ngày hôm nay" : String.join(", ", parts))
                                + ". Bấm các ô bên dưới để mở thêm hay đóng bớt."),
                "Xem đúng bản sẽ gửi", preview.context() + "\n\n" + preview.question(),
                List.of("Khoảng " + count(preview.tokens()) + " token, tốn nhiều nhất khoảng " + usd(preview.maxUsd())
                        + ". " + limit));
    }

    static FoldedText sending(ClaudeRequestResponse request) {
        return sent("Đã gửi cho Claude",
                List.of("Thường mất dưới một phút, lâu nhất 3 phút. Bot Claude sẽ trả lời ngay trong nhóm."), request);
    }

    /** @param posted bot Claude da dang duoc cau tra loi vao nhom */
    static FoldedText finished(ClaudeRequestResponse request, boolean posted, int sendsLeft) {
        List<String> lines = new ArrayList<>();
        if (request.status() == ClaudeStatus.FAILED) {
            lines.add(reason(request.failure()));
            if (request.failureDetail() != null) {
                lines.add("Claude ghi: \"" + request.failureDetail() + "\"");
            }
        } else if (!posted) {
            lines.add("Bot Claude không đăng được câu trả lời vào nhóm. Câu trả lời vẫn được giữ ở trang Trợ lý, phần"
                    + " Claude.");
        }
        if (Boolean.TRUE.equals(request.answerCut())) {
            lines.add("Câu trả lời bị cắt vì đã hết số token cho phép.");
        }
        lines.add((request.usd() == null
                ? ""
                : "Lần này tốn " + usd(request.usd()) + " (" + count(request.tokensIn()) + " token vào, "
                        + count(request.tokensOut()) + " token ra). ")
                + "Hôm nay còn " + sendsLeft + " lượt.");
        return sent(request.status() == ClaudeStatus.FAILED ? "Claude chưa trả lời được" : "Claude đã trả lời",
                lines, request);
    }

    private static FoldedText sent(String title, List<String> lines, ClaudeRequestResponse request) {
        List<String> before = new ArrayList<>(List.of(title));
        before.addAll(lines);
        return new FoldedText(before, SENT, request.context() + "\n\n" + request.question(), List.of());
    }

    /** Cung chu voi trang Tro ly (FAILURES, claude-view.ts). */
    static String reason(ClaudeFailure failure) {
        return switch (failure) {
            case KEY -> "Worker chưa có khóa Claude, hoặc Claude không nhận khóa đó. Cậu sửa worker.env rồi chạy docker"
                    + " compose up -d worker.";
            case REJECTED -> "Claude từ chối lần gửi này. Nếu là hết tiền nạp hay chạm hạn mức tháng thì cậu xem ở"
                    + " Claude Console.";
            case BUSY -> "Claude đang quá tải. Cậu thử lại sau ít phút.";
            case OFFLINE -> "Worker không nối được tới Claude nên chưa gửi gì. Cậu kiểm tra mạng của máy chủ.";
            case TIMEOUT -> "Quá 3 phút chưa xong nên tôi đã dừng. Claude có thể vẫn tính tiền lần này.";
            case EMPTY -> "Claude dùng hết số token cho phép mà chưa viết được câu trả lời. Cậu chia câu hỏi nhỏ hơn"
                    + " rồi thử lại.";
            case WORKER_OFF -> "Worker AI đang tắt nên chưa gửi gì.";
            case LOST -> "Mất liên lạc giữa chừng, không rõ Claude đã tính tiền chưa. Cậu xem ở Claude Console trước"
                    + " khi gửi lại.";
        };
    }

    private static String count(int value) {
        return NumberFormat.getIntegerInstance(VIETNAMESE).format(value);
    }

    private static String usd(BigDecimal value) {
        return value.setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',') + " USD";
    }
}
