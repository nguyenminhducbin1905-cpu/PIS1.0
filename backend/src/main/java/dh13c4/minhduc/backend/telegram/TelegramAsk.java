package dh13c4.minhduc.backend.telegram;

/**
 * Dieu chu muon trong mot tin: mot lenh (TG1), mot cau xa giao (QG2), goi Claude (TG10), hoac mot cau hoi hay cau nho
 * ghi so (TG7, TG9). Tat ca deu rong khi tin khong co chu, hoac la mot lenh go sai (TG3).
 *
 * @param claude cau hoi danh cho Claude; "" khi chi goi ten; null khi khong goi
 * @param text nguyen van tin, khi tin la mot cau hoi hoac mot cau xa giao
 */
record TelegramAsk(TelegramCommand command, SmallTalk talk, String claude, String text) {

    static TelegramAsk of(String text) {
        return TelegramCommand.parse(text)
                .map(command -> new TelegramAsk(command, null, null, null))
                .or(() -> SmallTalk.of(text).map(talk -> new TelegramAsk(null, talk, null, text.strip())))
                .or(() -> ClaudeCall.of(text).map(claude -> new TelegramAsk(null, null, claude, null)))
                .orElseGet(() -> new TelegramAsk(null, null, null, question(text)));
    }

    private static String question(String text) {
        return text == null || text.isBlank() || text.strip().startsWith("/") ? null : text.strip();
    }

    /** Phai doc bang luat hoac AI nen co the mat vai giay; lenh va cau xa giao thi co san cau dap. */
    boolean takesAWhile() {
        return talk == null && text != null;
    }

    /** Hai tin cung mot dieu thi chi dap mot lan: "chào" va "hi" khac chu nhung cung la loi chao. */
    Object topic() {
        return talk == null ? this : talk;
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
        return text != null ? "(cau hoi)" : "(khong hieu)";
    }
}
