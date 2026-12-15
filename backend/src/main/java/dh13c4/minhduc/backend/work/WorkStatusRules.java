package dh13c4.minhduc.backend.work;

import java.time.Instant;

/**
 * Luat chuyen trang thai cua Goal va Project (SRS R8), lop thuan: khong phu thuoc Spring hay DB.
 * Cac dieu kien dua tren du lieu ben ngoai (con task mo, con project ACTIVE) kiem o service.
 */
public final class WorkStatusRules {

    /** Trang thai kem moc hoan thanh; khop CHECK V3 (COMPLETED co moc, ACTIVE khong, ARCHIVED tuy). */
    public record State(WorkStatus status, Instant completedAt) {
    }

    private WorkStatusRules() {
    }

    /** ACTIVE thanh COMPLETED, dong dau completed_at. */
    public static State complete(State current, Instant now) {
        require(current.status() == WorkStatus.ACTIVE, "Chi hoan thanh duoc khi dang ACTIVE");
        return new State(WorkStatus.COMPLETED, now);
    }

    /** ACTIVE hoac COMPLETED thanh ARCHIVED; giu completed_at neu da hoan thanh roi cat. */
    public static State archive(State current) {
        require(current.status() != WorkStatus.ARCHIVED, "Da o trang thai ARCHIVED");
        return new State(WorkStatus.ARCHIVED, current.completedAt());
    }

    /** Khoi phuc tu ARCHIVED: co completed_at thi ve COMPLETED, khong thi ve ACTIVE. */
    public static State restore(State current) {
        require(current.status() == WorkStatus.ARCHIVED, "Chi khoi phuc duoc khi dang ARCHIVED");
        if (current.completedAt() != null) {
            return new State(WorkStatus.COMPLETED, current.completedAt());
        }
        return new State(WorkStatus.ACTIVE, null);
    }

    /** Mo lai COMPLETED ve ACTIVE, xoa completed_at. */
    public static State reopen(State current) {
        require(current.status() == WorkStatus.COMPLETED, "Chi mo lai duoc khi dang COMPLETED");
        return new State(WorkStatus.ACTIVE, null);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new WorkTransitionException(ConflictCode.INVALID_STATUS, message);
        }
    }
}
