package dh13c4.minhduc.backend.task;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Du lieu tho de tinh tien do cua cac project (gom ca subtask, vi subtask cung project voi cha). */
    @Query("""
            select new dh13c4.minhduc.backend.task.TaskProgressRow(
                t.id, t.projectId, t.parentTaskId, t.status, t.progress)
            from Task t
            where t.projectId in :projectIds
            """)
    List<TaskProgressRow> findProgressRows(@Param("projectIds") Collection<Long> projectIds);

    /** Dem task theo trang thai trong mot project (kiem tra "con viec mo" truoc khi COMPLETED). */
    long countByProjectIdAndStatusIn(Long projectId, Collection<TaskStatus> statuses);
}
