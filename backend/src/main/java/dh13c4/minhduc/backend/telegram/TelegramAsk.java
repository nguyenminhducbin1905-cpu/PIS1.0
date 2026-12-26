package dh13c4.minhduc.backend.telegram;

/**
 * Dieu chu muon trong mot tin: mot lenh (TG1), mot cau xa giao (QG2), goi Claude (TG10), hoac mot cau hoi hay cau nho
 * ghi so (TG7, TG9). Tat ca deu rong khi tin khong co chu, hoac la mot lenh go sai (TG3).
 *
 * @param claude cau hoi danh cho Claude; "" khi chi goi ten; null khi khong goi
 */
record TelegramAsk(TelegramCommand command, SmallTalk talk, String claude, String question) {

    static TelegramAsk of(String text) {
        return TelegramCommand.parse(text)
                .map(command -> new TelegramAsk(command, null, null, null))
                .or(() -> SmallTalk.of(text).map(talk -> new TelegramAsk(null, talk, null, null)))
                .or(() -> ClaudeCall.of(text).map(claude -> new TelegramAsk(null, null, claude, null)))
                .orElseGet(() -> new TelegramAsk(null, null, null, question(text)));
    }

    private static String question(String text) {
        return text == null || text.isBlank() || text.strip().startsWith("/") ? null : text.strip();
    }

    /** Ten ngan cho log; khong bao gio la chu cua tin. */
    String name() {
        if (command != null) {
            return "/" + command.keyword();
        }
        if (talk != null) {
            return talk.name();
        }
        if (claude != null) {
            return "(goi Claude)";
        }
        return question != null ? "(cau hoi)" : "(khong hieu)";
    }
}
