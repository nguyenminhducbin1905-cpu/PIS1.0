package dh13c4.minhduc.backend.reminder;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API nhac viec (SRS R12). Nhac duoc tao qua API rieng nay SAU KHI task hoac su kien da luu, nen hop dong API cua
 * task va su kien khong doi. Khong co thao tac sua nhac: xoa roi tao lai. Nhac tu dong truoc han do TaskService tao.
 */
@RestController
@RequestMapping("/api")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    /** Nhac cua task; includeSubtasks=true gom ca nhac cua subtask (dem cho hop xac nhan xoa task). */
    @GetMapping("/tasks/{taskId}/reminders")
    public List<ReminderResponse> listForTask(
            @PathVariable Long taskId, @RequestParam(defaultValue = "false") boolean includeSubtasks) {
        return reminderService.listForTask(taskId, includeSubtasks);
    }

    @PostMapping("/tasks/{taskId}/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    public ReminderResponse createForTask(@PathVariable Long taskId, @Valid @RequestBody ReminderRequest request) {
        return reminderService.createForTask(taskId, request);
    }

    @GetMapping("/events/{eventId}/reminders")
    public List<ReminderResponse> listForEvent(@PathVariable Long eventId) {
        return reminderService.listForEvent(eventId);
    }

    @PostMapping("/events/{eventId}/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    public ReminderResponse createForEvent(@PathVariable Long eventId, @Valid @RequestBody ReminderRequest request) {
        return reminderService.createForEvent(eventId, request);
    }

    @DeleteMapping("/reminders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        reminderService.delete(id);
    }

    /** Gui lai mot nhac FAILED; khong phai FAILED thi 409 REMINDER_NOT_FAILED. */
    @PostMapping("/reminders/{id}/resend")
    public ReminderResponse resend(@PathVariable Long id) {
        return reminderService.resend(id);
    }

    /** Gui lai hang loat cac nhac FAILED con trong cua so gui bu 12 gio. */
    @PostMapping("/reminders/resend-recent")
    public ReminderBulkResponse resendRecent() {
        return reminderService.resendRecent();
    }

    /** Xoa hang loat cac nhac FAILED da qua cua so gui bu (giao dien hoi xac nhan kem so luong truoc). */
    @PostMapping("/reminders/delete-stale-failed")
    public ReminderBulkResponse deleteStaleFailed() {
        return reminderService.deleteStaleFailed();
    }

    /** Nhac can chu y cho banner: FAILED, va bo qua vi qua gio trong 48 gio qua. */
    @GetMapping("/reminders/attention")
    public ReminderAttentionResponse attention() {
        return reminderService.attention();
    }
}
