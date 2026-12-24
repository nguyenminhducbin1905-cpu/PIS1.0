package dh13c4.minhduc.backend.ai;

/** Cac ham 4B duoc chon trong phieu (SRS H2). */
public enum AiFunction {
    TODAY,
    STATS,
    AGENDA,
    TASKS,
    SEARCH,
    NONE;

    /** Ham can khoang ngay; khoang do Java doc tu cau hoi (SRS H3). */
    boolean usesTime() {
        return this == STATS || this == AGENDA;
    }

    boolean usesProject() {
        return this == AGENDA || this == TASKS;
    }
}
