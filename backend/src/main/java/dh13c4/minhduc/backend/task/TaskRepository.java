package dh13c4.minhduc.backend.task;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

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

    /** Task co dong con nao khong (ke ca con da huy): dung cho luat do sau (R2). */
    boolean existsByParentTaskId(Long parentTaskId);

    List<Task> findByParentTaskId(Long parentTaskId);

    /** Cac con du dieu kien (khac status duoc loai tru, thuong la CANCELLED). */
    List<Task> findByParentTaskIdAndStatusNot(Long parentTaskId, TaskStatus excluded);

    long countByParentTaskIdAndStatusNot(Long parentTaskId, TaskStatus excluded);

    /** So con du dieu kien cua nhieu task cha trong mot truy van. */
    @Query("""
            select new dh13c4.minhduc.backend.task.ChildCount(t.parentTaskId, count(t))
            from Task t
            where t.parentTaskId in :parentIds and t.status <> :excluded
            group by t.parentTaskId
            """)
    List<ChildCount> countChildrenExcluding(
            @Param("parentIds") Collection<Long> parentIds, @Param("excluded") TaskStatus excluded);
}
