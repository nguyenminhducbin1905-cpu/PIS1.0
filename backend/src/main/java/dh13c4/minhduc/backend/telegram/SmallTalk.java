package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.common.VietnameseText;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Cau xa giao chu nhan cho bot (SRS QG2), lop thuan, khong goi AI. Ca tin phai la cau xa giao: con du mot chu la, vi du
 * "chào, mai có gì không", thi khong nhan, de cau hoi khong bi loi chao nuot mat.
 *
 * <p>Thu tu khai bao la do uu tien khi mot tin co nhieu y: "ok cảm ơn, ngủ ngon" duoc tra loi nhu loi chuc ngu ngon.
 * Trong cum chu, "*" la mot cach goi bot, "@" la ten mot AI khac ({@link Names}).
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
            "quan gia dau", "quan gia dau roi", "quan gia o dau", "tra loi di", "* ranh khong", "* co ranh khong",
            "* ban khong", "* co ban khong"),
    PRAISE("gioi", "tot", "hay", "tuyet", "tuyet voi", "dinh", "xuat sac"),
    WISHES(
            "giang sinh vui ve", "giang sinh an lanh", "merry christmas", "noel vui ve", "chuc mung nam moi",
            "nam moi vui ve", "happy new year", "cuoi tuan vui ve", "ngay moi tot lanh"),
    THANKS("cam on", "thanks", "thank you", "tks"),
    HOW_ARE_YOU("khoe khong", "the nao", "dao nay the nao"),
    DOING("* dang lam gi"),
    TIME(
            "may gio", "may gio roi", "bay gio la may gio", "bay gio may gio", "gio la may gio", "hom nay la thu may",
            "hom nay thu may", "nay la thu may", "nay thu may", "hom nay la ngay may", "hom nay ngay may",
            "hom nay la ngay bao nhieu", "hom nay ngay bao nhieu", "nay ngay may"),
    TIRED("met", "oai", "duoi", "buon ngu"),
    SAD("buon", "chan", "nan", "stress", "ap luc", "cang thang", "khong muon lam gi", "khong muon lam gi ca"),
    /** Hoi tham kieu nguoi Viet, hay gap hon "khỏe không". */
    ATE_YET("an com chua", "an chua", "an gi chua", "an sang chua", "an trua chua", "an toi chua"),
    AWAKE("ngu chua", "chua ngu", "chua ngu sao", "con thuc", "van con thuc"),
    JOKE(
            "ke chuyen cuoi", "ke mot chuyen cuoi", "ke cau chuyen cuoi", "ke chuyen vui", "ke chuyen hai",
            "ke gi vui", "ke gi do vui", "noi gi vui", "noi gi do vui", "noi gi do vui vui",
            "ke toi nghe mot chuyen cuoi", "ke cho toi nghe mot chuyen cuoi", "ke cho toi mot chuyen cuoi",
            "ke chuyen cuoi cho toi nghe", "ke nua", "ke tiep", "ke chuyen khac", "chuyen khac", "chuyen nua",
            "mot chuyen nua", "them chuyen nua"),
    RIDDLE("do vui", "do vui toi", "do toi", "do toi mot cau", "do vui toi mot cau", "ra cau do", "cau do khac"),
    WHO(
            "la ai", "* la ai", "* la gi", "* la cai gi", "* ten gi", "* ten la gi", "ten * la gi", "ten cua * la gi",
            "gioi thieu *", "gioi thieu ve *", "gioi thieu ban than", "gioi thieu ve ban than",
            "gioi thieu ban than *", "gioi thieu ve ban than *", "tu gioi thieu"),
    MACHINE(
            "* la nguoi", "* la may", "* la robot", "* la nguoi hay may", "* la nguoi hay la may", "* la may hay nguoi",
            "* la nguoi hay robot", "* la nguoi that", "* la nguoi that khong", "* co phai nguoi khong",
            "* co phai la nguoi khong", "* co phai nguoi that khong", "* co phai may khong", "* co phai robot khong",
            "* co phai la robot khong"),
    NOT_ANOTHER_AI(
            "* la @", "* co phai @ khong", "* co phai la @ khong", "* khac gi @", "* khac @ cho nao",
            "* khac @ the nao", "* voi @ khac gi nhau", "* va @ khac gi nhau", "* voi @ khac nhau cho nao"),
    MAKER(
            "ai tao ra *", "ai lam ra *", "ai viet ra *", "ai sinh ra *", "ai lap trinh *", "ai lap trinh ra *",
            "* do ai tao ra", "* do ai lam ra", "* do ai viet ra", "* duoc ai tao ra"),
    AGE("* bao nhieu tuoi", "* may tuoi", "* sinh nam nao", "* sinh ngay nao", "* sinh nam bao nhieu"),
    HOME(
            "* o dau", "* dang o dau", "* song o dau", "* chay o dau", "* o cho nao", "nha * o dau", "nha cua * o dau"),
    /** "toi" la chu dem, nen phai co cum rieng: khong thi "tôi là ai" duoc tra loi bang ten cua bot. */
    OWNER(
            "toi la ai", "tao la ai", "minh la ai", "biet toi la ai khong", "co biet toi la ai khong",
            "biet tao la ai khong", "co biet tao la ai khong", "ai la chu *", "ai la chu cua *", "chu cua * la ai"),
    /** 4B hay lay chuyen trong cac luot mau ra ke nhu chuyen cua chu, nen cau nay soan san. */
    ABOUT_OWNER(
            "* biet gi ve toi", "* biet nhung gi ve toi", "* biet gi ve toi khong", "* nho gi ve toi",
            "* nho gi ve toi khong", "* co nho gi ve toi khong", "* nho toi khong", "* co nho toi khong",
            "* hieu toi khong", "* co hieu toi khong"),
    INTRODUCE(
            "lam duoc gi", "lam duoc nhung gi", "lam gi duoc", "co the lam gi", "co the lam duoc gi", "biet lam gi",
            "biet lam nhung gi", "giup duoc gi", "giup gi duoc", "giup gi duoc cho", "start", "help", "tro giup",
            "huong dan", "lenh", "co lenh gi", "menu"),
    GOODBYE(
            "tam biet", "bye", "bye bye", "hen gap lai", "di day", "di tam day", "di an day", "di an com day",
            "di hoc day", "di lam day", "di choi day", "di ra ngoai day"),
    GOOD_NIGHT("ngu ngon", "di ngu", "ngu day", "good night", "g9"),
    /** Hay gap khi chu tra loi mot tin nhac; xep uu tien nhat vi phai noi ro bot chua ghi so ho duoc. */
    DONE("xong", "hoan thanh", "done"),
    /** Chu noi khong muon song nua. Khong co cum chu rieng: chi can tin co y do ({@link #DANGER}). */
    IN_DANGER;

    /**
     * Viet co dau, vi bo dau thi "từ từ" cung la "tự tử". "Mệt muốn chết" hay "muốn chết cười" chi la cach noi, khong
     * tinh.
     */
    private static final Pattern DANGER = Pattern.compile("(?<!\\p{L})(?:tự (?:tử|sát|vẫn)"
            + "|tự làm (?:đau|hại) (?:mình|bản thân)"
            + "|(?:không|chẳng|hết|chả) (?:còn )?(?:muốn|thiết) sống(?! (?:ở|chung|cùng|với|trong|xa|gần|như|kiểu))"
            + "|(?:^|(?:tôi|mình|tao|em|tớ|chỉ) )muốn chết(?! (?:cười|mệt|đói|cóng|ngất|khiếp)))(?!\\p{L})");

    /** Nam o lop rieng vi ham dung cua enum chay truoc cac hang static cua chinh enum. */
    private static final class Names {

        static final List<String> OF_BOT =
                List.of("ban", "cau", "may", "m", "em", "pis", "ai pis", "quan gia", "bot");
        static final List<String> OF_OTHER_AIS = List.of("claude", "chatgpt", "chat gpt", "gemini", "siri");
    }

    /** Chu dem va cach goi, bo qua duoc: "cảm ơn quản gia nhiều nhé" cung la "cảm ơn". */
    private static final Set<String> FILLERS = Set.of(
            "quan", "gia", "pis", "ban", "cau", "em", "chu", "toi", "minh", "a", "ha", "nhe", "nha", "nhi",
            "ne", "di", "ghe", "nhieu", "lam", "qua", "rat", "roi", "r", "day", "the", "vay", "luon", "chuc",
            "het", "thoi", "haha", "hihi", "hehe");

    private final List<List<String>> phrases;

    SmallTalk(String... phrases) {
        this.phrases = Arrays.stream(phrases)
                .flatMap(phrase -> each(phrase, "*", Names.OF_BOT))
                .flatMap(phrase -> each(phrase, "@", Names.OF_OTHER_AIS))
                .map(phrase -> List.of(phrase.split(" ")))
                .toList();
    }

    private static Stream<String> each(String phrase, String mark, List<String> names) {
        return phrase.contains(mark) ? names.stream().map(name -> phrase.replace(mark, name)) : Stream.of(phrase);
    }

    static Optional<SmallTalk> of(String text) {
        if (text == null) {
            return Optional.empty();
        }
        if (DANGER.matcher(Normalizer.normalize(text, Normalizer.Form.NFC).strip().toLowerCase(Locale.ROOT)).find()) {
            return Optional.of(IN_DANGER);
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
