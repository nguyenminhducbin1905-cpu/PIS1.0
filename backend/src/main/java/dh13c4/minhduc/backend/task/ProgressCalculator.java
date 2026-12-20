package dh13c4.minhduc.backend.task;

import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Cong thuc tien do Goal va Project (SRS R1, R9), lop thuan: khong phu thuoc Spring hay DB.
 * Day la NOI DUY NHAT dinh nghia "la" va cach tinh tien do.
 *
 * <ul>
 *   <li>Con du dieu kien = subtask co trang thai khac CANCELLED. La = task khong co con du dieu kien.</li>
 *   <li>Chi tinh cac la khac CANCELLED. Khong co la nao thi tra ve rong ("chua co tien do").</li>
 *   <li>Trung binh progress cua cac la, lam tron mot lan o cuoi (nua len); bang 100 chi khi moi la
 *       deu DONE, con lai toi da 99 (de khop CHECK: progress 100 thi phai DONE).</li>
 * </ul>
 */
public final class ProgressCalculator {

    private static final int MAX_WHEN_NOT_ALL_DONE = 99;

    private ProgressCalculator() {
    }

    /**
     * Id cac task KHONG phai la: co it nhat mot con du dieu kien (subtask khac CANCELLED). Dung chung cho tien do va
     * trang Hom nay (SRS T3) de chi co mot dinh nghia "la".
     *
     * @param tasks phai gom ca cac subtask (ke ca da huy) cua nhung task can xet
     */
    public static <T> Set<Long> parentsWithEligibleChildren(
            Collection<T> tasks, Function<T, Long> parentId, Function<T, TaskStatus> status) {
        return tasks.stream()
                .filter(task -> parentId.apply(task) != null && status.apply(task) != TaskStatus.CANCELLED)
                .map(parentId)
                .collect(Collectors.toSet());
    }

    public static OptionalInt calculate(Collection<TaskProgressRow> tasks) {
        // Task co it nhat mot con du dieu kien thi khong phai la.
        Set<Long> parentsWithEligibleChildren =
                parentsWithEligibleChildren(tasks, TaskProgressRow::parentTaskId, TaskProgressRow::status);

        List<TaskProgressRow> leaves = tasks.stream()
                .filter(task -> task.status() != TaskStatus.CANCELLED)
                .filter(task -> !parentsWithEligibleChildren.contains(task.id()))
                .toList();

        if (leaves.isEmpty()) {
            return OptionalInt.empty();
        }
        if (leaves.stream().allMatch(task -> task.status() == TaskStatus.DONE)) {
            return OptionalInt.of(100);
        }

        int sum = leaves.stream().mapToInt(TaskProgressRow::progress).sum();
        int count = leaves.size();
        int roundedHalfUp = (2 * sum + count) / (2 * count);
        return OptionalInt.of(Math.min(roundedHalfUp, MAX_WHEN_NOT_ALL_DONE));
    }
}
