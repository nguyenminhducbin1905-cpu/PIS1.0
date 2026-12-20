package dh13c4.minhduc.backend.project;

import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Project "da dong" theo R7 (cung la "dich da dong" cua R12): Project khong ACTIVE, hoac thuoc Goal khong ACTIVE. Dung
 * chung cho trang Hom nay, Lich va Thong ke.
 */
public final class ClosedProjects {

    private ClosedProjects() {
    }

    public static Set<Long> ids(Collection<Project> projects, Collection<Goal> goals) {
        Map<Long, WorkStatus> goalStatus = goals.stream().collect(Collectors.toMap(Goal::getId, Goal::getStatus));
        return projects.stream()
                .filter(project -> project.getStatus() != WorkStatus.ACTIVE
                        || (project.getGoalId() != null
                                && goalStatus.getOrDefault(project.getGoalId(), WorkStatus.ACTIVE)
                                        != WorkStatus.ACTIVE))
                .map(Project::getId)
                .collect(Collectors.toSet());
    }
}
