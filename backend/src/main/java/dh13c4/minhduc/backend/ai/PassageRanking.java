package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.common.VietnameseText;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Chon cac doan dang doc nhat cho mot tu khoa (SRS H5), lop thuan: xep theo nghia (do giong co san cua tung doan), xep
 * theo chu khong phan biet dau (BM25), roi ghep hai thu hang bang RRF. Hai cach hut o hai cho khac nhau: theo nghia yeu
 * khi tu khoa thieu dau, theo chu yeu khi nguoi hoi dung chu khac luc ghi. Cung cach so chu do cho biet cau tra loi cua
 * 4B dua vao doan nao.
 *
 * <p>Ban mau la experiment/rag.py, ban da dung de chon cach tim. Hai ben phai cho cung ket qua tren bo bai
 * experiment/ranking.json (PassageRankingTest), nen khong sua rieng mot ben.
 */
final class PassageRanking {

    /** So doan dua cho 4B. */
    private static final int KEPT = 5;
    /** Hai so thuong dung cua BM25: lap lai mot chu thi cong them it dan, doan dai thi bot diem. */
    private static final double K1 = 1.2;
    private static final double B = 0.75;
    /** So thuong dung cua RRF. */
    private static final int RRF_K = 60;
    private static final Pattern WORD = Pattern.compile("[a-z0-9]+");

    private PassageRanking() {
    }

    /** Toi da {@link #KEPT} doan, dang doc nhat truoc. Cac doan trung chu nhau chi tinh mot. */
    static List<Passage> best(String keyword, List<Passage> passages) {
        Map<String, Passage> byContent = new LinkedHashMap<>();
        passages.forEach(passage -> byContent.putIfAbsent(passage.content(), passage));
        List<Passage> distinct = List.copyOf(byContent.values());

        Map<Passage, Double> points = new HashMap<>();
        addRanks(points, ranked(distinct, Passage::similarity));
        addRanks(points, ranked(distinct, wordScores(keyword, distinct)::get));
        return ranked(distinct, points::get).stream().limit(KEPT).toList();
    }

    /**
     * Cau tra loi dua vao nhung doan nao (BR-23): doan trung chu voi no nhat, roi moi doan them duoc chu ma cac doan
     * truoc khong co. Chu da nam trong cau hoi thi khong tinh la them. Khong trung doan nao thi dua ra ca, de chu tu doi
     * chieu.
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

    private static void addRanks(Map<Passage, Double> points, List<Passage> ranked) {
        for (int index = 0; index < ranked.size(); index++) {
            points.merge(ranked.get(index), 1.0 / (RRF_K + index + 1), Double::sum);
        }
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
