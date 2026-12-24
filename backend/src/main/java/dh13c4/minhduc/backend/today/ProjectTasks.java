package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskDue;
import dh13c4.minhduc.backend.today.TaskSnapshotReader.TaskSnapshot;
import dh13c4.minhduc.backend.today.TodayRules.EffectiveDue;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Viec cua mot Project cho cau tra loi cua AI (SRS H2, ham TASKS): cung du lieu voi trang Task, kem han hieu luc (T4)
 * nhu trang Hom nay. Viec da huy thi bo.
 */
@Service
public class ProjectTasks {

    private final TaskSnapshotReader snapshots;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public ProjectTasks(TaskSnapshotReader snapshots, AccountTimeZone accountTimeZone, Clock clock) {
        this.snapshots = snapshots;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    /** Viec cua mot Project (rong la moi Project va Inbox): han gan truoc, khong han o cuoi, roi uu tien, roi id. */
    @Transactional(readOnly = true)
    public List<TodayTaskResponse> of(Long projectId) {
        ZoneId zone = accountTimeZone.current();
        Instant now = clock.instant();
        TaskSnapshot snapshot = snapshots.read();
        List<TaskDue> dues = snapshot.byId().values().stream()
                .filter(task -> task.getStatus() != TaskStatus.CANCELLED)
                .filter(task -> projectId == null || projectId.equals(task.getProjectId()))
                .map(task -> {
                    EffectiveDue due = TodayRules.effectiveDue(task, snapshot.byId(), Task::getId,
                            Task::getParentTaskId, Task::getDueAt);
                    boolean overdue = task.getStatus().isOpen() && due.at() != null && due.at().isBefore(now);
                    return new TaskDue(task.getId(), due.at(), due.source(), overdue);
                })
                .toList();
        return snapshots.describe(snapshot, dues, zone).values().stream()
                .sorted(Comparator
                        .comparing(TodayTaskResponse::effectiveDueAt, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(item -> item.task().priority().code())
                        .thenComparing(item -> item.task().id()))
                .toList();
    }
}
