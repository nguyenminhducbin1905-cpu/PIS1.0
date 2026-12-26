package dh13c4.minhduc.backend.telegram;

import java.util.List;

/**
 * Cau tra loi cho mot tin cua chu.
 *
 * @param fromAi cau nay danh cho AI trong nha, ke ca khi AI khong tra loi duoc: luc do chu co the muon nho Claude (TG8)
 * @param projectId Project ma cau tra loi noi toi; rong neu khong co
 * @param buttons cac hang nut di kem cau tra loi, vi du Luu va Huy cua mot ban nhap (TG9)
 */
public record BotAnswer(String text, boolean fromAi, Long projectId, List<List<Button>> buttons) {

    public BotAnswer(String text, boolean fromAi, Long projectId) {
        this(text, fromAi, projectId, List.of());
    }

    static BotAnswer withoutAi(String text) {
        return new BotAnswer(text, false, null);
    }
}
