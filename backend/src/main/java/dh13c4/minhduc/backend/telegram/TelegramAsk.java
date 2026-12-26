package dh13c4.minhduc.backend.telegram;

/**
 * Dieu chu muon trong mot tin: mot lenh (TG1), mot cau xa giao (QG2), hoac mot cau hoi cho AI (TG7). Ca ba deu rong khi
 * tin khong co chu, hoac la mot lenh go sai (TG3).
 */
record TelegramAsk(TelegramCommand command, SmallTalk talk, String question) {

    static TelegramAsk of(String text) {
        return TelegramCommand.parse(text)
                .map(command -> new TelegramAsk(command, null, null))
                .or(() -> SmallTalk.of(text).map(talk -> new TelegramAsk(null, talk, null)))
                .orElseGet(() -> new TelegramAsk(null, null, question(text)));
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
        return question != null ? "(cau hoi)" : "(khong hieu)";
    }
}
