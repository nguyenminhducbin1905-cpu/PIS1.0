package dh13c4.minhduc.backend.task;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRescheduleHistoryRepository extends JpaRepository<TaskRescheduleHistory, Long> {

    /** Moi nhat truoc; cung thoi diem thi id lon hon truoc. */
    List<TaskRescheduleHistory> findByTaskIdOrderByCreatedAtDescIdDesc(Long taskId);

    long countByTaskId(Long taskId);
}
