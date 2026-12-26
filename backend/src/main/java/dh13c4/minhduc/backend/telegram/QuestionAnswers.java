package dh13c4.minhduc.backend.telegram;

import java.util.Optional;

/**
 * Noi bot dua cau hoi cua chu cho AI trong nha (SRS TG7). Cai dat nam o goi ai: goi do da dung goi nay cho lenh va cau
 * xa giao (QG5), nen goi nay khong goi nguoc lai.
 */
public interface QuestionAnswers {

    /** Mot tin san sang de gui; AI nghi hoac qua gio thi la mot cau noi ro nhu vay, khong nem loi. */
    BotAnswer answer(String question);

    /** Chu bam mot nut cua ban nhap thay doi (TG9): noi dung moi cua tin do. Rong khi nut khong phai cua phan nay. */
    default Optional<BotAnswer> changed(Press press) {
        return Optional.empty();
    }
}
