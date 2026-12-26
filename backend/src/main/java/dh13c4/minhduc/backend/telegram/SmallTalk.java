package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.common.VietnameseText;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Cau xa giao chu nhan cho bot (SRS QG2), lop thuan, khong goi AI. Ca tin phai la cau xa giao: con du mot chu la, vi du
 * "chào, mai có gì không", thi khong nhan, de cau hoi khong bi loi chao nuot mat.
 *
 * <p>Thu tu khai bao la do uu tien khi mot tin co nhieu y: "ok cảm ơn, ngủ ngon" duoc tra loi nhu loi chuc ngu ngon.
 */
enum SmallTalk {
    ACKNOWLEDGE("ok", "oke", "okay", "okie", "u", "uh", "um", "da", "vang", "duoc", "dc"),
    GREETING(
            "chao", "xin chao", "chao buoi sang", "chao buoi trua", "chao buoi chieu", "chao buoi toi", "oi", "e",
            "hi", "hello", "hey", "alo", "good morning"),
    /** Hoi xem bot con o do khong. "dau roi" phai kem ten bot, vi bo dau thi "đau rồi" cung nhu vay. */
    CALLED(
            "co ai khong", "co ai o day khong", "co ai o do khong", "co ai day khong", "co ai do khong",
            "ai o day khong",
            "co ai trong nhom khong", "co ai trong nay khong", "co ai nghe khong", "co do khong", "co day khong",
            "co o do khong", "co o day khong", "con do khong", "con o do khong", "con day khong", "con thuc khong",
            "co nghe khong", "nghe khong", "nghe ro khong", "o day khong", "pis dau", "pis dau roi", "pis o dau",
            "quan gia dau", "quan gia dau roi", "quan gia o dau", "tra loi di"),
    PRAISE("gioi", "tot", "hay", "tuyet", "tuyet voi", "dinh", "xuat sac"),
    WISHES(
            "giang sinh vui ve", "giang sinh an lanh", "merry christmas", "noel vui ve", "chuc mung nam moi",
            "nam moi vui ve", "happy new year", "cuoi tuan vui ve", "ngay moi tot lanh"),
    THANKS("cam on", "thanks", "thank you", "tks"),
    HOW_ARE_YOU("khoe khong", "the nao", "dao nay the nao"),
    TIRED("met", "oai", "duoi", "buon", "buon ngu", "chan", "nan", "stress", "ap luc", "cang thang"),
    INTRODUCE(
            "la ai", "lam duoc gi", "lam duoc nhung gi", "biet lam gi", "giup duoc gi", "start", "help", "tro giup",
            "huong dan", "lenh", "co lenh gi", "menu"),
    GOODBYE("tam biet", "bye", "bye bye", "hen gap lai", "di day"),
    GOOD_NIGHT("ngu ngon", "di ngu", "ngu day", "good night", "g9"),
    /** Hay gap khi chu tra loi mot tin nhac; xep uu tien nhat vi phai noi ro bot chua ghi so ho duoc. */
    DONE("xong", "hoan thanh", "done");

    /** Chu dem va cach goi, bo qua duoc: "cảm ơn quản gia nhiều nhé" cung la "cảm ơn". */
    private static final Set<String> FILLERS = Set.of(
            "quan", "gia", "pis", "ban", "cau", "chu", "toi", "minh", "a", "nhe", "nha", "nhi", "ne", "nhieu", "lam",
            "qua", "rat", "roi", "day", "the", "vay", "luon", "chuc", "het");

    private final List<List<String>> phrases;

    SmallTalk(String... phrases) {
        this.phrases = Arrays.stream(phrases).map(phrase -> List.of(phrase.split(" "))).toList();
    }

    static Optional<SmallTalk> of(String text) {
        if (text == null) {
            return Optional.empty();
        }
        List<String> words = words(text);
        if (words.isEmpty() && text.codePoints().anyMatch(Character::isEmoji)) {
            return Optional.of(ACKNOWLEDGE);
        }
        SmallTalk found = null;
        int at = 0;
        while (at < words.size()) {
            Match match = longestMatch(words.subList(at, words.size()));
            if (match != null) {
                found = found == null || match.talk().compareTo(found) > 0 ? match.talk() : found;
                at += match.length();
            } else if (FILLERS.contains(words.get(at))) {
                at++;
            } else {
                return Optional.empty();
            }
        }
        return Optional.ofNullable(found);
    }

    private record Match(SmallTalk talk, int length) {
    }

    /** Cum dai nhat khop o dau: "chào buổi sáng" khong bi doc thanh "chào" roi con du hai chu. */
    private static Match longestMatch(List<String> words) {
        Match longest = null;
        for (SmallTalk talk : values()) {
            for (List<String> phrase : talk.phrases) {
                boolean longer = longest == null || phrase.size() > longest.length();
                if (longer && phrase.size() <= words.size() && words.subList(0, phrase.size()).equals(phrase)) {
                    longest = new Match(talk, phrase.size());
                }
            }
        }
        return longest;
    }

    /** Chu thuong, bo dau, bo dau cau va bieu tuong: "Cảm ơn nhé! 🙏" thanh [cam, on, nhe]. */
    private static List<String> words(String text) {
        return Arrays.stream(VietnameseText.stripMarks(text).split("[^a-z0-9]+"))
                .filter(word -> !word.isEmpty())
                .map(word -> word.equals("k") || word.equals("ko") || word.equals("hok") ? "khong" : word)
                .toList();
    }
}
