package dh13c4.minhduc.backend.task;

import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Instant;
import java.util.List;

/**
 * Luat trang thai va tien do cua Task (SRS R3, R4), lop thuan: khong phu thuoc Spring hay DB.
 * Day la NOI DUY NHAT quyet dinh status, progress, completed_at, cancelled_at cua mot task.
 * Moi ket qua phai thoa cac CHECK cua DB (V1, V2): DONE khi va chi khi progress = 100 va co completed_at;
 * CANCELLED khi va chi khi co cancelled_at; TODO thi progress = 0.
 */
public final class TaskStateRules {

    /** Bon truong do luat quan ly. */
    public record State(TaskStatus status, int progress, Instant completedAt, Instant cancelledAt) {
    }

    private TaskStateRules() {
    }

    // ---- Task la (R3) ----

    /** Dat progress: 0 giu trang thai (tru DONE ve TODO), 1-99 thanh IN_PROGRESS, 100 thanh DONE. */
    public static State setProgress(State current, int progress, Instant now) {
        requireNotCancelled(current);
        if (progress < 0 || progress > 100) {
            throw new IllegalArgumentException("progress phai tu 0 den 100");
        }
        if (progress == 100) {
            return done(current, now);
        }
        if (progress == 0) {
            TaskStatus status = current.status() == TaskStatus.DONE ? TaskStatus.TODO : current.status();
            return new State(status, 0, null, null);
        }
        return new State(TaskStatus.IN_PROGRESS, progress, null, null);
    }

    /** Dat trang thai TODO, IN_PROGRESS hoac DONE (CANCELLED di qua {@link #cancel}). */
    public static State setStatus(State current, SettableStatus target, Instant now) {
        requireNotCancelled(current);
        return switch (target) {
            case TODO -> new State(TaskStatus.TODO, 0, null, null);
            case IN_PROGRESS -> current.status() == TaskStatus.DONE
                    ? new State(TaskStatus.IN_PROGRESS, 0, null, null)
                    : new State(TaskStatus.IN_PROGRESS, current.progress(), null, null);
            case DONE -> done(current, now);
        };
    }

    /** Mo lai task DONE hoac CANCELLED: ve TODO, progress 0, xoa moc thoi gian. */
    public static State reopen(State current) {
        require(
                current.status() == TaskStatus.DONE || current.status() == TaskStatus.CANCELLED,
                ConflictCode.NOT_REOPENABLE,
                "Chi mo lai duoc task DONE hoac CANCELLED");
        return new State(TaskStatus.TODO, 0, null, null);
    }

    /** Huy task dang mo; task DONE phai mo lai truoc, DONE sang CANCELLED khong duoc. */
    public static State cancel(State current, Instant now) {
        require(current.status().isOpen(), ConflictCode.NOT_CANCELABLE,
                "Chi huy duoc task dang mo (TODO, IN_PROGRESS)");
        return new State(TaskStatus.CANCELLED, current.progress(), null, now);
    }

    // ---- Task cha (R4) ----

    /**
     * Gia tri cua task cha suy ra tu cac con du dieu kien (khac CANCELLED), khong nhap tay:
     * tat ca DONE thi DONE, tat ca TODO thi TODO, con lai IN_PROGRESS. progress dung chung cong thuc
     * cua {@link ProgressCalculator} (lam tron mot lan, toi da 99 tru khi tat ca DONE). completed_at cua
     * cha la completed_at lon nhat trong cac con (on dinh moi lan tinh lai).
     *
     * @param eligibleChildren cac con khac CANCELLED, khong rong
     * @param latestChildCompletedAt completed_at lon nhat trong cac con DONE
     */
    public static State deriveParent(List<TaskProgressRow> eligibleChildren, Instant latestChildCompletedAt) {
        if (eligibleChildren.isEmpty()) {
            throw new IllegalArgumentException("Task cha phai co it nhat mot con du dieu kien");
        }
        boolean allDone = eligibleChildren.stream().allMatch(child -> child.status() == TaskStatus.DONE);
        boolean allTodo = eligibleChildren.stream().allMatch(child -> child.status() == TaskStatus.TODO);

        TaskStatus status = allDone ? TaskStatus.DONE : allTodo ? TaskStatus.TODO : TaskStatus.IN_PROGRESS;
        int progress = ProgressCalculator.calculate(eligibleChildren).orElseThrow();
        return new State(status, progress, allDone ? latestChildCompletedAt : null, null);
    }

    // ---- Ham phu ----

    /** Da DONE thi giu nguyen (khong ghi moc moi); chua DONE thi thanh DONE kem completed_at. */
    private static State done(State current, Instant now) {
        if (current.status() == TaskStatus.DONE) {
            return current;
        }
        return new State(TaskStatus.DONE, 100, now, null);
    }

    private static void requireNotCancelled(State current) {
        require(current.status() != TaskStatus.CANCELLED, ConflictCode.TASK_CANCELLED,
                "Task da CANCELLED, chi Mo lai duoc");
    }

    private static void require(boolean condition, ConflictCode code, String message) {
        if (!condition) {
            throw new WorkTransitionException(code, message);
        }
    }
}
