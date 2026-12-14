package dh13c4.minhduc.backend.task;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /** Loc tuy chon: projectId, inbox=true (task khong thuoc project nao), parentTaskId, status. */
    @GetMapping
    public List<TaskResponse> list(
            @RequestParam(required = false) Long projectId,
            @RequestParam(defaultValue = "false") boolean inbox,
            @RequestParam(required = false) Long parentTaskId,
            @RequestParam(required = false) TaskStatus status) {
        return taskService.list(projectId, inbox, parentTaskId, status);
    }

    @GetMapping("/{id}")
    public TaskResponse get(@PathVariable Long id) {
        return taskService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@Valid @RequestBody TaskCreateRequest request) {
        return taskService.create(request);
    }

    @PutMapping("/{id}")
    public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskUpdateRequest request) {
        return taskService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        taskService.delete(id);
    }

    @PutMapping("/{id}/progress")
    public TaskResponse setProgress(@PathVariable Long id, @Valid @RequestBody TaskProgressRequest request) {
        return taskService.setProgress(id, request.progress());
    }

    @PutMapping("/{id}/status")
    public TaskResponse setStatus(@PathVariable Long id, @Valid @RequestBody TaskStatusRequest request) {
        return taskService.setStatus(id, request.status());
    }

    @PostMapping("/{id}/reopen")
    public TaskResponse reopen(@PathVariable Long id) {
        return taskService.reopen(id);
    }

    /** Huy task dang mo; task cha huy luon cac con dang mo (R6). */
    @PostMapping("/{id}/cancel")
    public TaskResponse cancel(@PathVariable Long id) {
        return taskService.cancel(id);
    }

    /** Doi han: duong duy nhat doi due_at sau luc tao, ghi lich su (R10). dueAt rong la bo han. */
    @PutMapping("/{id}/due-at")
    public TaskResponse reschedule(@PathVariable Long id, @Valid @RequestBody TaskRescheduleRequest request) {
        return taskService.reschedule(id, request.dueAt(), request.reason());
    }

    /** Lich su doi han cua task, moi nhat truoc. */
    @GetMapping("/{id}/reschedules")
    public List<RescheduleResponse> reschedules(@PathVariable Long id) {
        return taskService.listReschedules(id);
    }
}
