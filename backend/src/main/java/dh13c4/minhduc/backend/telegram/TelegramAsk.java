package dh13c4.minhduc.backend.telegram;

/** Dieu chu muon trong mot tin: mot lenh (TG1), mot cau xa giao (QG2), hoac cau bot khong hieu (ca hai deu rong). */
record TelegramAsk(TelegramCommand command, SmallTalk talk) {

    static TelegramAsk of(String text) {
        return TelegramCommand.parse(text)
                .map(command -> new TelegramAsk(command, null))
                .orElseGet(() -> new TelegramAsk(null, SmallTalk.of(text).orElse(null)));
    }

    /** Ten ngan cho log; khong bao gio la chu cua tin. */
    String name() {
        if (command != null) {
            return "/" + command.keyword();
        }
        return talk != null ? talk.name() : "(khong hieu)";
    }
}
