package dh13c4.minhduc.backend.project;

import dh13c4.minhduc.backend.work.WorkStatus;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByGoalId(Long goalId, Sort sort);

    List<Project> findByGoalIdIn(Collection<Long> goalIds);

    long countByGoalIdAndStatus(Long goalId, WorkStatus status);
}
