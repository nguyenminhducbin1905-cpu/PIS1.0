package dh13c4.minhduc.backend.ai;

/**
 * Vi sao mot lan Hoi Claude khong co cau tra loi (SRS H9). Ten ma la hop dong voi giao dien va voi worker
 * (worker/app/claude.py): doi ten thi doi ca hai noi.
 */
public enum ClaudeFailure {
    /** Worker chua co khoa, hoac Claude khong nhan khoa do. */
    KEY,
    /** Claude tu choi: het tien nap, cham han muc thang, yeu cau sai. Loi nguyen van nam o failureDetail. */
    REJECTED,
    /** Claude qua tai. */
    BUSY,
    /** Worker khong noi duoc toi Claude: chua gui gi. */
    OFFLINE,
    /** Qua app.claude.answer-within. */
    TIMEOUT,
    /** Claude dung het so token cho phep ma chua viet chu nao. */
    EMPTY,
    /** Worker dang tat: chua gui gi. */
    WORKER_OFF,
    /** Mat lien lac giua chung, khong ro Claude da tinh tien chua. */
    LOST
}
