package dh13c4.minhduc.backend.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test thuan (khong Spring, khong DB) cho luat chan lan nhau, tren do thi dung trong bo nho. */
class BlockingRulesTest {

    private static final long A = 1;
    private static final long B = 2;
    private static final long C = 3;
    private static final long P = 10;
    private static final long CHILD = 11;
    private static final long SIBLING = 12;

    /** Do thi trong bo nho: moi task co the bi chan boi mot task va co the co mot cha. */
    private static final class FakeGraph implements BlockingRules.Graph {
        private final Map<Long, Long> blockedBy = new HashMap<>();
        private final Map<Long, Long> parent = new HashMap<>();

        FakeGraph blocks(long blocked, long blocker) {
            blockedBy.put(blocked, blocker);
            return this;
        }

        FakeGraph childOf(long child, long parentId) {
            parent.put(child, parentId);
            return this;
        }

        @Override
        public Long blockedBy(Long taskId) {
            return blockedBy.get(taskId);
        }

        @Override
        public Long parent(Long taskId) {
            return parent.get(taskId);
        }

        @Override
        public List<Long> children(Long taskId) {
            return parent.entrySet().stream()
                    .filter(entry -> taskId.equals(entry.getValue()))
                    .map(Map.Entry::getKey)
                    .toList();
        }
    }

    // ---- reaches ----

    @Test
    void reachesFollowsTheBlockerChain() {
        FakeGraph graph = new FakeGraph().blocks(A, B).blocks(B, C);

        assertThat(BlockingRules.reaches(graph, A, C)).isTrue();
        assertThat(BlockingRules.reaches(graph, C, A)).isFalse();
    }

    @Test
    void reachesFollowsParentToChildEdges() {
        // P cho cac con cua no (R4); CHILD cho C thi P cung phu thuoc C.
        FakeGraph graph = new FakeGraph().childOf(CHILD, P).blocks(CHILD, C);

        assertThat(BlockingRules.reaches(graph, P, C)).isTrue();
        assertThat(BlockingRules.reaches(graph, CHILD, P)).isFalse();
    }

    @Test
    void aTaskReachesItself() {
        assertThat(BlockingRules.reaches(new FakeGraph(), A, A)).isTrue();
    }

    @Test
    void reachesTerminatesOnAnExistingCycle() {
        FakeGraph graph = new FakeGraph().blocks(A, B).blocks(B, A);

        assertThat(BlockingRules.reaches(graph, A, C)).isFalse();
    }

    // ---- requireCanBlock ----

    @Test
    void unrelatedTasksCanBlockEachOtherAndManyTasksCanWaitForTheSameOne() {
        FakeGraph graph = new FakeGraph().blocks(B, A);

        // C cung cho A giong B: nhieu task cho mot task la hop le.
        assertThatCode(() -> BlockingRules.requireCanBlock(graph, C, A)).doesNotThrowAnyException();
    }

    @Test
    void aDirectCycleIsRejected() {
        FakeGraph graph = new FakeGraph().blocks(A, B);

        assertThatThrownBy(() -> BlockingRules.requireCanBlock(graph, B, A))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void aLongerCycleIsRejected() {
        // A cho B, B cho C; cho C cho A se khep thanh vong.
        FakeGraph graph = new FakeGraph().blocks(A, B).blocks(B, C);

        assertThatThrownBy(() -> BlockingRules.requireCanBlock(graph, C, A))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void aParentAndItsSubtaskCannotBlockEachOtherInEitherDirection() {
        FakeGraph graph = new FakeGraph().childOf(CHILD, P);

        assertThatThrownBy(() -> BlockingRules.requireCanBlock(graph, CHILD, P))
                .isInstanceOf(WorkTransitionException.class);
        assertThatThrownBy(() -> BlockingRules.requireCanBlock(graph, P, CHILD))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void siblingsCanBlockEachOther() {
        FakeGraph graph = new FakeGraph().childOf(CHILD, P).childOf(SIBLING, P);

        assertThatCode(() -> BlockingRules.requireCanBlock(graph, SIBLING, CHILD)).doesNotThrowAnyException();
    }

    @Test
    void aCycleThroughTheImplicitParentEdgeIsRejected() {
        // Y cho P; CHILD la con cua P. Cho CHILD cho Y se thanh: CHILD, Y, P, roi P cho CHILD (cha cho con).
        long y = 20;
        FakeGraph graph = new FakeGraph().childOf(CHILD, P).blocks(y, P);

        assertThatThrownBy(() -> BlockingRules.requireCanBlock(graph, CHILD, y))
                .isInstanceOf(WorkTransitionException.class);
    }

    // ---- requireCanBeSubtask ----

    @Test
    void anUnrelatedTaskCanBecomeASubtask() {
        FakeGraph graph = new FakeGraph();

        assertThatCode(() -> BlockingRules.requireCanBeSubtask(graph, A, P, null)).doesNotThrowAnyException();
        assertThatCode(() -> BlockingRules.requireCanBeSubtask(graph, A, P, B)).doesNotThrowAnyException();
    }

    @Test
    void aTaskBlockedByItsNewParentCannotBecomeItsSubtask() {
        assertThatThrownBy(() -> BlockingRules.requireCanBeSubtask(new FakeGraph(), A, P, P))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void aTaskWhoseNewParentIsBlockedByItCannotBecomeItsSubtask() {
        FakeGraph graph = new FakeGraph().blocks(P, A);

        assertThatThrownBy(() -> BlockingRules.requireCanBeSubtask(graph, A, P, null))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void becomingASubtaskIsRejectedWhenItsBlockerChainLeadsBackToTheParent() {
        // A cho Y, Y cho P. Gan A lam con cua P thi P cho A, A cho Y, Y cho P: vong.
        long y = 20;
        FakeGraph graph = new FakeGraph().blocks(y, P);

        assertThatThrownBy(() -> BlockingRules.requireCanBeSubtask(graph, A, P, y))
                .isInstanceOf(WorkTransitionException.class);
    }
}
