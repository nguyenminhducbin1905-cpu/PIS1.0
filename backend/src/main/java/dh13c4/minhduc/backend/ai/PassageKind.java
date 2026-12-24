package dh13c4.minhduc.backend.ai;

/** Noi {@link AiFunction#SEARCH} tim duoc (SRS H5). */
public enum PassageKind {
    MEMORY("memory_id"),
    TASK("task_id"),
    EVENT("event_id");

    /** Cot khoa ngoai cua nguon nay trong ai.embedding. */
    final String column;

    PassageKind(String column) {
        this.column = column;
    }
}
