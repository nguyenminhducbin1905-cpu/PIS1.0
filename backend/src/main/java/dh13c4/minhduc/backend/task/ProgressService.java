package dh13c4.minhduc.backend.task;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lay du lieu task va dua cho ProgressCalculator; ket qua khong co khoa nghia la chua co tien do. */
@Service
public class ProgressService {

    private final TaskRepository tasks;

    public ProgressService(TaskRepository tasks) {
        this.tasks = tasks;
    }

    /** projectId sang tien do cua project do. */
    @Transactional(readOnly = true)
    public Map<Long, Integer> byProject(Collection<Long> projectIds) {
        Map<Long, Long> groupOfProject = projectIds.stream()
                .collect(Collectors.toMap(Function.identity(), Function.identity(), (a, b) -> a));
        return calculate(groupOfProject);
    }

    /**
     * Gom nhieu project thanh mot nhom (vi du Goal) roi tinh tien do chung cua nhom.
     *
     * @param groupOfProject projectId sang id cua nhom chua no
     * @return groupId sang tien do
     */
    @Transactional(readOnly = true)
    public Map<Long, Integer> byGroup(Map<Long, Long> groupOfProject) {
        return calculate(groupOfProject);
    }

    private Map<Long, Integer> calculate(Map<Long, Long> groupOfProject) {
        if (groupOfProject.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<TaskProgressRow>> rowsByGroup = tasks.findProgressRows(groupOfProject.keySet()).stream()
                .collect(Collectors.groupingBy(row -> groupOfProject.get(row.projectId())));

        Map<Long, Integer> result = new HashMap<>();
        rowsByGroup.forEach((group, rows) ->
                ProgressCalculator.calculate(rows).ifPresent(progress -> result.put(group, progress)));
        return result;
    }
}
