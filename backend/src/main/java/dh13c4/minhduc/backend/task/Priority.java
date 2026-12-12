package dh13c4.minhduc.backend.task;

/** Do uu tien: DB luu so 1 (cao nhat) den 3 (thap nhat); API dung ten (SRS R11). */
public enum Priority {
    HIGH((short) 1),
    MEDIUM((short) 2),
    LOW((short) 3);

    private final short code;

    Priority(short code) {
        this.code = code;
    }

    public short code() {
        return code;
    }

    public static Priority fromCode(short code) {
        for (Priority priority : values()) {
            if (priority.code == code) {
                return priority;
            }
        }
        throw new IllegalArgumentException("Khong co do uu tien ung voi so " + code);
    }
}
