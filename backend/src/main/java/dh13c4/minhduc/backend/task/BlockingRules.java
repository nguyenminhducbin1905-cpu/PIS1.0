package dh13c4.minhduc.backend.task;

import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Luat chan lan nhau giua cac task (SRS lat C), lop thuan: khong phu thuoc Spring hay DB.
 *
 * <p>Do thi phu thuoc co hai loai canh: task di toi task chan no (blocked_by_task_id), va task cha di toi
 * tung subtask cua no (cha chi xong khi cac con xong, luat R4). Them mot canh tao ra vong khi tu dich cua
 * canh co the di nguoc ve nguon: vong thang (A cho B, B cho A), vong dai (A, B, C, A) va vong ngam qua cha-con
 * (subtask cho chinh cha cua no thi khong bao gio xong).
 */
public final class BlockingRules {

    /** Cach doc cau truc hien co cua cac task; service doc tu DB, test dung ban do trong bo nho. */
    public interface Graph {
        /** id task chan task nay, hoac null. */
        Long blockedBy(Long taskId);

        /** id task cha, hoac null. */
        Long parent(Long taskId);

        /** id cac subtask (ke ca da huy), co the rong. */
        List<Long> children(Long taskId);
    }

    private BlockingRules() {
    }

    /**
     * Kiem tra mot task co the bi chan boi mot task khac (taskId khac blockerId, ca hai da ton tai). Tra 409 khi:
     * cha va subtask cua no chan nhau (PARENT_CHILD_BLOCK, thua vi cha von da cho con), hoac them canh nay tao
     * vong (BLOCK_CYCLE).
     */
    public static void requireCanBlock(Graph graph, Long taskId, Long blockerId) {
        if (areParentAndChild(graph, taskId, blockerId)) {
            throw parentChildBlock();
        }
        if (reaches(graph, blockerId, taskId)) {
            throw new WorkTransitionException(ConflictCode.BLOCK_CYCLE, "Quan he chan tao ra vong cho nhau");
        }
    }

    /**
     * Kiem tra task co the thanh subtask cua parentId (them canh cha den con). blockerId la task chan no sau
     * thay doi (co the null). Tra 409 khi cha bi chan boi chinh no hoac no bi chan boi cha (PARENT_CHILD_BLOCK),
     * hoac tao vong (BLOCK_CYCLE).
     */
    public static void requireCanBeSubtask(Graph graph, Long taskId, Long parentId, Long blockerId) {
        boolean parentBlockedByTask = taskId.equals(graph.blockedBy(parentId));
        boolean taskBlockedByParent = blockerId != null && blockerId.equals(parentId);
        if (parentBlockedByTask || taskBlockedByParent) {
            throw parentChildBlock();
        }
        // Canh moi: cha cho task. Vong neu tu task di theo canh chan co the toi cha.
        if (blockerId != null && reaches(graph, blockerId, parentId)) {
            throw new WorkTransitionException(ConflictCode.BLOCK_CYCLE, "Gan subtask nay tao ra vong cho nhau");
        }
    }

    /** Tu {@code from} di theo canh chan va canh cha-den-con co toi duoc {@code target} khong (tinh ca from = target). */
    public static boolean reaches(Graph graph, Long from, Long target) {
        Set<Long> visited = new HashSet<>();
        Deque<Long> pending = new ArrayDeque<>();
        pending.push(from);
        while (!pending.isEmpty()) {
            Long current = pending.pop();
            if (current.equals(target)) {
                return true;
            }
            if (!visited.add(current)) {
                continue;
            }
            Long blocker = graph.blockedBy(current);
            if (blocker != null) {
                pending.push(blocker);
            }
            graph.children(current).forEach(pending::push);
        }
        return false;
    }

    private static boolean areParentAndChild(Graph graph, Long first, Long second) {
        return second.equals(graph.parent(first)) || first.equals(graph.parent(second));
    }

    private static WorkTransitionException parentChildBlock() {
        return new WorkTransitionException(
                ConflictCode.PARENT_CHILD_BLOCK, "Task cha va subtask cua no khong chan nhau (cha von da cho cac con)");
    }
}
