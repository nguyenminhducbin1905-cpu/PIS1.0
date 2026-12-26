package dh13c4.minhduc.backend.telegram;

import java.util.List;

/** Nut Hoi Claude trong nhom (SRS TG8). Cai dat nam o goi ai, cung ly do voi {@link QuestionAnswers}. */
public interface ClaudeButtons {

    /**
     * Cac hang nut duoi mot cau tra loi trong nhom; rong khi khong co nut nao.
     *
     * @param question null khi tin do khong phai cau hoi (lenh, cau xa giao)
     */
    List<List<Button>> under(String question, BotAnswer answer);

    /** Chu vua bam mot nut. Tra ve mot cau ngan (duoi 200 ky tu) hien ngay tren man hinh, hoac null. */
    String pressed(Press press);

    /**
     * Chu goi Claude bang loi (TG10): dang ban xem truoc duoi tin do, chua gui gi. Tra ve mot cau noi ro vi sao khong
     * dang duoc, hoac null.
     */
    String called(String question, long messageId);
}
