package dh13c4.minhduc.backend.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.task.TaskStateRules.State;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

/**
 * Bang chuyen trang thai cua task la (R3) va cach suy task cha (R4), lop thuan. Moi ket qua deu duoc kiem
 * lai cac CHECK cua DB (V1, V2) de CHECK nao bi cham thi lo o day chu khong o luc chay that.
 */
class TaskStateRulesTest {

    private static final Instant EARLIER = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-10T08:00:00Z");

    private static State todo() {
        return new State(TaskStatus.TODO, 0, null, null);
    }

    private static State inProgress(int progress) {
        return new State(TaskStatus.IN_PROGRESS, progress, null, null);
    }

    private static State done(Instant completedAt) {
        return new State(TaskStatus.DONE, 100, completedAt, null);
    }

    private static State cancelled(int progress, Instant cancelledAt) {
        return new State(TaskStatus.CANCELLED, progress, null, cancelledAt);
    }

    /** Cac CHECK cua DB: DONE khi va chi khi progress 100 va co completed_at; CANCELLED khi va chi khi co cancelled_at; TODO thi 0. */
    private static void assertSatisfiesDatabaseChecks(State state) {
        assertThat(state.progress()).isBetween(0, 100);
        assertThat(state.status() == TaskStatus.DONE).isEqualTo(state.completedAt() != null);
        assertThat(state.status() == TaskStatus.DONE).isEqualTo(state.progress() == 100);
        assertThat(state.status() == TaskStatus.CANCELLED).isEqualTo(state.cancelledAt() != null);
        if (state.status() == TaskStatus.TODO) {
            assertThat(state.progress()).isZero();
        }
    }

    // ---- Dat progress ----

    static Stream<Arguments> setProgressCases() {
        return Stream.of(
                Arguments.of("TODO + 0 giu TODO", todo(), 0, todo()),
                Arguments.of("IN_PROGRESS + 0 giu IN_PROGRESS o 0%", inProgress(30), 0, inProgress(0)),
                Arguments.of("TODO + 1 thanh IN_PROGRESS", todo(), 1, inProgress(1)),
                Arguments.of("TODO + 99 thanh IN_PROGRESS", todo(), 99, inProgress(99)),
                Arguments.of("IN_PROGRESS + 100 thanh DONE kem completed_at", inProgress(30), 100, done(NOW)),
                Arguments.of("DONE + 0 ve TODO, xoa completed_at", done(EARLIER), 0, todo()),
                Arguments.of("DONE + 50 thanh IN_PROGRESS, xoa completed_at", done(EARLIER), 50, inProgress(50)),
                Arguments.of("DONE + 100 giu nguyen completed_at", done(EARLIER), 100, done(EARLIER)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("setProgressCases")
    void setProgress(String name, State initial, int progress, State expected) {
        State actual = TaskStateRules.setProgress(initial, progress, NOW);

        assertThat(actual).isEqualTo(expected);
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void setProgressIsRejectedOnACancelledTask() {
        assertThatThrownBy(() -> TaskStateRules.setProgress(cancelled(10, EARLIER), 50, NOW))
                .isInstanceOf(WorkTransitionException.class);
    }

    // ---- Dat trang thai ----

    static Stream<Arguments> setStatusCases() {
        return Stream.of(
                Arguments.of("IN_PROGRESS dat TODO ve 0", inProgress(30), SettableStatus.TODO, todo()),
                Arguments.of("DONE dat TODO ve 0, xoa completed_at", done(EARLIER), SettableStatus.TODO, todo()),
                Arguments.of("TODO dat IN_PROGRESS", todo(), SettableStatus.IN_PROGRESS, inProgress(0)),
                Arguments.of("IN_PROGRESS dat IN_PROGRESS giu progress", inProgress(30), SettableStatus.IN_PROGRESS,
                        inProgress(30)),
                Arguments.of("DONE dat IN_PROGRESS ve 0, xoa completed_at", done(EARLIER), SettableStatus.IN_PROGRESS,
                        inProgress(0)),
                Arguments.of("TODO dat DONE thanh 100 kem completed_at", todo(), SettableStatus.DONE, done(NOW)),
                Arguments.of("IN_PROGRESS dat DONE thanh 100", inProgress(30), SettableStatus.DONE, done(NOW)),
                Arguments.of("DONE dat DONE giu nguyen completed_at", done(EARLIER), SettableStatus.DONE,
                        done(EARLIER)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("setStatusCases")
    void setStatus(String name, State initial, SettableStatus target, State expected) {
        State actual = TaskStateRules.setStatus(initial, target, NOW);

        assertThat(actual).isEqualTo(expected);
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void setStatusIsRejectedOnACancelledTask() {
        assertThatThrownBy(() -> TaskStateRules.setStatus(cancelled(10, EARLIER), SettableStatus.TODO, NOW))
                .isInstanceOf(WorkTransitionException.class);
    }

    // ---- Mo lai va Huy ----

    @Test
    void reopenFromDoneOrCancelledGoesBackToTodo() {
        assertThat(TaskStateRules.reopen(done(EARLIER))).isEqualTo(todo());
        assertThat(TaskStateRules.reopen(cancelled(40, EARLIER))).isEqualTo(todo());
    }

    @Test
    void reopenIsRejectedOnAnOpenTask() {
        assertThatThrownBy(() -> TaskStateRules.reopen(todo())).isInstanceOf(WorkTransitionException.class);
        assertThatThrownBy(() -> TaskStateRules.reopen(inProgress(30))).isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void cancelAnOpenTaskKeepsItsProgress() {
        State fromTodo = TaskStateRules.cancel(todo(), NOW);
        State fromInProgress = TaskStateRules.cancel(inProgress(30), NOW);

        assertThat(fromTodo).isEqualTo(cancelled(0, NOW));
        assertThat(fromInProgress).isEqualTo(cancelled(30, NOW));
        assertSatisfiesDatabaseChecks(fromTodo);
        assertSatisfiesDatabaseChecks(fromInProgress);
    }

    @Test
    void cancelIsRejectedOnDoneOrAlreadyCancelledTasks() {
        // DONE sang CANCELLED khong duoc: phai mo lai truoc.
        assertThatThrownBy(() -> TaskStateRules.cancel(done(EARLIER), NOW))
                .isInstanceOf(WorkTransitionException.class);
        assertThatThrownBy(() -> TaskStateRules.cancel(cancelled(10, EARLIER), NOW))
                .isInstanceOf(WorkTransitionException.class);
    }

    // ---- Suy task cha (R4) ----

    private static TaskProgressRow child(long id, TaskStatus status, int progress) {
        return new TaskProgressRow(id, 1L, 100L, status, progress);
    }

    @Test
    void parentIsDoneWhenEveryChildIsDone() {
        State actual = TaskStateRules.deriveParent(
                List.of(child(1, TaskStatus.DONE, 100), child(2, TaskStatus.DONE, 100)), NOW);

        assertThat(actual).isEqualTo(done(NOW));
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void parentIsTodoWhenEveryChildIsTodo() {
        State actual = TaskStateRules.deriveParent(
                List.of(child(1, TaskStatus.TODO, 0), child(2, TaskStatus.TODO, 0)), NOW);

        assertThat(actual).isEqualTo(todo());
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void parentIsInProgressForAnyMixAndAveragesTheChildren() {
        State actual = TaskStateRules.deriveParent(
                List.of(child(1, TaskStatus.DONE, 100), child(2, TaskStatus.TODO, 0)), NOW);

        assertThat(actual).isEqualTo(inProgress(50));
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void parentCanBeInProgressAtZeroPercent() {
        State actual = TaskStateRules.deriveParent(
                List.of(child(1, TaskStatus.IN_PROGRESS, 0), child(2, TaskStatus.TODO, 0)), NOW);

        assertThat(actual).isEqualTo(inProgress(0));
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void parentProgressIsCappedAt99UntilEveryChildIsDone() {
        // 9 con DONE va 1 con 95%: trung binh 99,5 lam tron len se la 100 nhung cha chua duoc DONE.
        List<TaskProgressRow> children = new ArrayList<>();
        for (long id = 1; id <= 9; id++) {
            children.add(child(id, TaskStatus.DONE, 100));
        }
        children.add(child(10, TaskStatus.IN_PROGRESS, 95));

        State actual = TaskStateRules.deriveParent(children, NOW);

        assertThat(actual).isEqualTo(inProgress(99));
        assertSatisfiesDatabaseChecks(actual);
    }

    @Test
    void parentCompletedAtIsTheLatestChildCompletedAt() {
        State actual = TaskStateRules.deriveParent(
                List.of(child(1, TaskStatus.DONE, 100), child(2, TaskStatus.DONE, 100)), EARLIER);

        assertThat(actual.completedAt()).isEqualTo(EARLIER);
    }

    @Test
    void parentWithoutEligibleChildrenCannotBeDerived() {
        assertThatThrownBy(() -> TaskStateRules.deriveParent(List.of(), NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
