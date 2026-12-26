package dh13c4.minhduc.backend.telegram;

/**
 * Cau tra loi cho mot tin cua chu.
 *
 * @param fromAi cau nay danh cho AI trong nha, ke ca khi AI khong tra loi duoc: luc do chu co the muon nho Claude (TG8)
 * @param projectId Project ma cau tra loi noi toi; rong neu khong co
 */
public record BotAnswer(String text, boolean fromAi, Long projectId) {

    static BotAnswer withoutAi(String text) {
        return new BotAnswer(text, false, null);
    }
}
