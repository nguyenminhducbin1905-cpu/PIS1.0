package dh13c4.minhduc.backend.ai;

import java.time.Duration;

/**
 * Mot lan hoi AI: gio han chung cho moi loi goi mo hinh cua cau hoi do, va nhung gi da ton de ghi {@link AiLog}. Do
 * bang System.nanoTime, khong bang Clock dung chung, vi ban thuc nghiem dat dong ho co dinh.
 */
final class AiRun {

    private final long startedAt = System.nanoTime();
    private final Duration limit;
    private String model;
    private int modelCalls;
    private int tokensIn;
    private int tokensOut;
    private AiOutcome outcome = AiOutcome.ANSWERED;

    AiRun(Duration limit) {
        this.limit = limit;
    }

    /** Phan gio han con lai; het thi dung han, khong goi them. */
    Duration remaining() {
        Duration left = limit.minusNanos(System.nanoTime() - startedAt);
        if (!left.isPositive()) {
            throw new AiUnavailableException(AiOutcome.TIMEOUT, "Het gio han sau " + modelCalls + " loi goi mo hinh");
        }
        return left;
    }

    /** Mot loi goi 4B vua xong. Doi chu thanh vector thi khong tinh. */
    void add(String usedModel, int in, int out) {
        model = usedModel;
        modelCalls++;
        tokensIn += in;
        tokensOut += out;
    }

    /** 4B hong giua chung nhung van co cai de dua cho chu: nhat ky ghi dung ly do, khong ghi la da tra loi. */
    void unfinished(AiOutcome reason) {
        outcome = reason;
    }

    AiOutcome outcome() {
        return outcome;
    }

    String model() {
        return model;
    }

    int modelCalls() {
        return modelCalls;
    }

    int tokensIn() {
        return tokensIn;
    }

    int tokensOut() {
        return tokensOut;
    }

    int elapsedMillis() {
        return Math.toIntExact(Duration.ofNanos(System.nanoTime() - startedAt).toMillis());
    }
}
