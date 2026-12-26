package dh13c4.minhduc.backend.telegram;

/**
 * Mot lan chu bam nut trong nhom (SRS TG8).
 *
 * @param id so cua lan bam, de bao Telegram la da nhan
 * @param data chuoi cua nut, xem {@link Button}
 * @param messageId tin co nut do
 * @param questionId tin ma tin do tra loi, tuc cau hoi cua chu; rong khi chu da xoa cau hoi
 * @param question chu cua cau hoi do
 */
public record Press(String id, String data, long messageId, Long questionId, String question) {

    /** Tin de tra loi vao: cau hoi, hoac tin co nut khi cau hoi khong con. */
    public long replyTo() {
        return questionId != null ? questionId : messageId;
    }
}
