package dh13c4.minhduc.backend.ai;

/** Ket cuc cua mot cau hoi co hoi AI, ghi trong {@link AiLog}. */
public enum AiOutcome {
    ANSWERED,
    /** Khong noi duoc worker hoac Ollama: AI dang nghi. */
    OFFLINE,
    /** Qua gio han (app.ai.answer-within). */
    TIMEOUT,
    /** Worker hoac Ollama bao loi; ly do nam trong log cua worker. */
    FAILED
}
