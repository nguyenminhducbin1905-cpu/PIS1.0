package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.common.VietnameseText;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Chon cac doan dang doc nhat cho mot tu khoa (SRS H5), lop thuan: lay do giong theo nghia co san cua tung doan, cong
 * them mot chut cho doan trung chu (BM25, khong phan biet dau). Nghia la chinh, vi nguoi hoi thuong dung chu khac luc
 * ghi; phan trung chu do cho cac tu khoa thieu dau. Cung cach so chu do cho biet cau tra loi cua 4B dua vao doan nao.
 *
 * <p>Ban mau la experiment/rag.py, ban da dung de chon cach tim. Hai ben phai cho cung ket qua tren bo bai
 * experiment/ranking.json (PassageRankingTest), nen khong sua rieng mot ben.
 */
final class PassageRanking {

    /** So doan va tong so ky tu dua cho 4B, de loi nhac luon vua cua so ngu canh (SRS H7). */
    private static final int KEPT = 8;
    private static final int LONGEST = 5000;
    /** Doan trung chu nhat duoc cong bay nhieu vao do giong. Chon tren cau luyen (experiment/README.md). */
    private static final double WORD_SHARE = 0.1;
    /** Hai so thuong dung cua BM25: lap lai mot chu thi cong them it dan, doan dai thi bot diem. */
    private static final double K1 = 1.2;
    private static final double B = 0.75;
    private static final Pattern WORD = Pattern.compile("[a-z0-9]+");

    private PassageRanking() {
    }

    /** Dang doc nhat truoc, trong gioi han {@link #KEPT} va {@link #LONGEST}. Cac doan trung chu nhau chi tinh mot. */
    static List<Passage> best(String keyword, List<Passage> passages) {
        Map<String, Passage> byContent = new LinkedHashMap<>();
        passages.forEach(passage -> byContent.putIfAbsent(passage.content(), passage));
        List<Passage> distinct = List.copyOf(byContent.values());

        Map<Passage, Double> byWords = wordScores(keyword, distinct);
        double mostWords = byWords.values().stream().max(Comparator.naturalOrder()).orElse(1.0);
        double nearest = distinct.stream()
                .map(Passage::similarity)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(0.0);

        List<Passage> ranked = ranked(distinct,
                passage -> score(passage.similarity(), nearest, byWords.get(passage), mostWords));
        List<Passage> best = new ArrayList<>();
        int room = LONGEST;
        for (Passage passage : ranked) {
            room -= passage.content().length();
            if (best.size() == KEPT || room < 0) {
                break;
            }
            best.add(passage);
        }
        return best;
    }

    /** Doan chua kip co vector ma co chu trung thi coi nhu gan nghia nhat; khong chu nao trung thi bo qua (null). */
    private static Double score(Double similarity, double nearest, Double words, double mostWords) {
        if (words == null) {
            return similarity;
        }
        return (similarity == null ? nearest : similarity) + WORD_SHARE * words / mostWords;
    }

    /**
     * Cau tra loi dua vao nhung doan nao (BR-23): doan trung chu voi no nhat, roi moi doan them duoc chu ma cac doan
     * truoc khong co. Chu da nam trong cau hoi thi khong tinh la them. Khong trung doan nao thi dua ra ca, de chu tu
     * doi chieu.
     */
    static List<Passage> usedIn(String answer, String question, List<Passage> passages) {
        Set<String> left = words(answer).collect(Collectors.toSet());
        words(question).forEach(left::remove);
        List<Passage> used = new ArrayList<>();
        for (Passage passage : ranked(passages, wordScores(answer, passages)::get)) {
            Set<String> own = words(passage.content()).collect(Collectors.toSet());
            if (left.removeAll(own) || used.isEmpty()) {
                used.add(passage);
            }
        }
        return used.isEmpty() ? passages : used;
    }

    /** Cac doan co diem, diem cao truoc; bang diem thi giu thu tu cu. */
    private static List<Passage> ranked(List<Passage> passages, Function<Passage, Double> score) {
        return passages.stream()
                .filter(passage -> score.apply(passage) != null)
                .sorted(Comparator.comparing(score).reversed())
                .toList();
    }

    /** Diem BM25 cua cac doan co it nhat mot chu trung voi tu khoa. */
    private static Map<Passage, Double> wordScores(String keyword, List<Passage> passages) {
        Map<Passage, Map<String, Long>> counts = new HashMap<>();
        passages.forEach(passage -> counts.put(passage,
                words(passage.content()).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))));
        double averageLength = counts.values().stream().mapToLong(PassageRanking::length).average().orElse(1);

        Map<Passage, Double> scores = new HashMap<>();
        words(keyword).forEach(word -> {
            List<Passage> containing =
                    passages.stream().filter(passage -> counts.get(passage).containsKey(word)).toList();
            double rarity = Math.log(1 + (passages.size() - containing.size() + 0.5) / (containing.size() + 0.5));
            containing.forEach(passage -> {
                long times = counts.get(passage).get(word);
                double lengthFactor = 1 - B + B * length(counts.get(passage)) / averageLength;
                scores.merge(passage, rarity * times * (K1 + 1) / (times + K1 * lengthFactor), Double::sum);
            });
        });
        return scores;
    }

    private static long length(Map<String, Long> counts) {
        return counts.values().stream().mapToLong(Long::longValue).sum();
    }

    private static Stream<String> words(String text) {
        return WORD.matcher(VietnameseText.stripMarks(text)).results().map(MatchResult::group);
    }
}
