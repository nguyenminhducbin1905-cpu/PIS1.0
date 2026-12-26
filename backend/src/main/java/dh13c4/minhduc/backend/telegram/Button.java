package dh13c4.minhduc.backend.telegram;

/**
 * Mot nut duoi tin cua bot (SRS TG8).
 *
 * @param data Telegram gui lai dung chuoi nay khi chu bam; toi da 64 byte
 * @param main nut chinh, to mau
 */
public record Button(String text, String data, boolean main) {

    public Button(String text, String data) {
        this(text, data, false);
    }
}
