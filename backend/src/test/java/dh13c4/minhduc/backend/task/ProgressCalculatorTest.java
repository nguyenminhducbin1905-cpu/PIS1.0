package dh13c4.minhduc.backend.task;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** Test thuan (khong Spring, khong DB) cho cong thuc tien do R1, R9. */
class ProgressCalculatorTest {

    private static final Long PROJECT = 1L;

    private static TaskProgressRow row(long id, Long parentId, TaskStatus status, int progress) {
        return new TaskProgressRow(id, PROJECT, parentId, status, progress);
    }

    private static OptionalInt calculate(TaskProgressRow... rows) {
        return ProgressCalculator.calculate(List.of(rows));
    }

    @Test
    void noTasksMeansNoProgress() {
        assertThat(calculate()).isEmpty();
    }

    @Test
    void onlyCancelledTasksMeanNoProgress() {
        assertThat(calculate(row(1, null, TaskStatus.CANCELLED, 40), row(2, null, TaskStatus.CANCELLED, 0)))
                .isEmpty();
    }

    @Test
    void singleLeafUsesItsOwnProgress() {
        assertThat(calculate(row(1, null, TaskStatus.IN_PROGRESS, 40))).hasValue(40);
    }

    @Test
    void averagesTheLeaves() {
        assertThat(calculate(row(1, null, TaskStatus.IN_PROGRESS, 40), row(2, null, TaskStatus.DONE, 100)))
                .hasValue(70);
    }

    @Test
    void roundsHalfUpOnlyOnceAtTheEnd() {
        // (1 + 0) / 2 = 0,5 lam tron len thanh 1.
        assertThat(calculate(row(1, null, TaskStatus.IN_PROGRESS, 1), row(2, null, TaskStatus.TODO, 0)))
                .hasValue(1);
    }

    @Test
    void doesNotRoundUpBelowHalf() {
        // (1 + 0 + 0) / 3 = 0,33 lam tron thanh 0.
        assertThat(calculate(
                        row(1, null, TaskStatus.IN_PROGRESS, 1),
                        row(2, null, TaskStatus.TODO, 0),
                        row(3, null, TaskStatus.TODO, 0)))
                .hasValue(0);
    }

    @Test
    void isCappedAt99UnlessEveryLeafIsDone() {
        // 9 la DONE va 1 la 95%: trung binh 99,5 lam tron len se thanh 100 nhung chua xong het.
        List<TaskProgressRow> rows = new ArrayList<>();
        for (long id = 1; id <= 9; id++) {
            rows.add(row(id, null, TaskStatus.DONE, 100));
        }
        rows.add(row(10, null, TaskStatus.IN_PROGRESS, 95));

        assertThat(ProgressCalculator.calculate(rows)).hasValue(99);
    }

    @Test
    void isExactly100WhenEveryLeafIsDone() {
        assertThat(calculate(row(1, null, TaskStatus.DONE, 100), row(2, null, TaskStatus.DONE, 100)))
                .hasValue(100);
    }

    @Test
    void cancelledLeavesAreIgnored() {
        // Chi con la DONE, nen 100.
        assertThat(calculate(row(1, null, TaskStatus.DONE, 100), row(2, null, TaskStatus.CANCELLED, 50)))
                .hasValue(100);
    }

    @Test
    void inProgressAtZeroPercentStillCounts() {
        assertThat(calculate(row(1, null, TaskStatus.IN_PROGRESS, 0), row(2, null, TaskStatus.DONE, 100)))
                .hasValue(50);
    }

    @Test
    void parentWithSubtasksIsNotALeaf() {
        // Task cha (progress luu 80) co hai subtask 100 va 0: chi hai subtask duoc tinh.
        assertThat(calculate(
                        row(1, null, TaskStatus.IN_PROGRESS, 80),
                        row(2, 1L, TaskStatus.DONE, 100),
                        row(3, 1L, TaskStatus.TODO, 0)))
                .hasValue(50);
    }

    @Test
    void parentWhoseSubtasksAreAllCancelledBecomesALeaf() {
        assertThat(calculate(row(1, null, TaskStatus.IN_PROGRESS, 60), row(2, 1L, TaskStatus.CANCELLED, 30)))
                .hasValue(60);
    }

    @Test
    void cancelledParentWithDoneSubtaskStillCountsTheSubtask() {
        // Cha CANCELLED bi loai, nhung subtask DONE cua no van la la va duoc tinh.
        assertThat(calculate(
                        row(1, null, TaskStatus.CANCELLED, 0),
                        row(2, 1L, TaskStatus.DONE, 100),
                        row(3, null, TaskStatus.TODO, 0)))
                .hasValue(50);
    }

    @Test
    void cancelledSubtaskDoesNotMakeParentALeafWhenAnotherSubtaskIsEligible() {
        assertThat(calculate(
                        row(1, null, TaskStatus.IN_PROGRESS, 90),
                        row(2, 1L, TaskStatus.CANCELLED, 0),
                        row(3, 1L, TaskStatus.IN_PROGRESS, 20)))
                .hasValue(20);
    }
}
