package dh13c4.minhduc.backend.reminder;

import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.reminder.ReminderRules.AttemptResult;
import dh13c4.minhduc.backend.reminder.ReminderRules.Decision;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.user.OwnerAccount;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cac buoc doc ghi CSDL cua bo lap lich (SRS R12), moi buoc mot transaction ngan. Tach khoi {@link ReminderDispatcher}
 * vi goi noi bo trong cung mot class thi @Transactional khong co tac dung, va de viec goi kenh gui nam NGOAI
 * transaction (khong giu ket noi DB trong luc cho mang).
 */
@Service
class ReminderStore {

    private static final String UNKNOWN_ERROR = "Lỗi không rõ";

    private final ReminderRepository reminders;
    private final NotificationLogRepository logs;
    private final TaskRepository tasks;
    private final CalendarEventRepository events;
    private final ProjectRepository projects;
    private final GoalRepository goals;
    private final OwnerAccount owner;
    private final Duration catchUpWindow;

    ReminderStore(
            ReminderRepository reminders,
            NotificationLogRepository logs,
            TaskRepository tasks,
            CalendarEventRepository events,
            ProjectRepository projects,
            GoalRepository goals,
            OwnerAccount owner,
            @Value("${app.reminder.catch-up-window}") Duration catchUpWindow) {
        this.reminders = reminders;
        this.logs = logs;
        this.tasks = tasks;
        this.events = events;
        this.projects = projects;
        this.goals = goals;
        this.owner = owner;
        this.catchUpWindow = catchUpWindow;
    }

    /** Nhac PENDING da toi luc xet (lan thu tiep, hoac gio nhac), som nhat truoc, toi da limit nhac. */
    @Transactional(readOnly = true)
    public List<Long> dueIds(Instant now, int limit) {
        return reminders.findDueIds(ReminderStatus.PENDING, now, PageRequest.of(0, limit));
    }

    /**
     * Xet mot nhac theo {@link ReminderRules#decide}. Bo qua thi ghi luon (SKIPPED kem ly do va mot dong nhat ky) va
     * tra ve rong; chua toi luc cung rong. Can gui thi tra ve noi dung tin, de goi kenh NGOAI transaction.
     */
    @Transactional
    public Optional<String> prepare(Long reminderId, Instant now) {
        Reminder reminder = reminders.findById(reminderId).orElse(null);
        if (reminder == null || reminder.getStatus() != ReminderStatus.PENDING) {
            return Optional.empty();
        }
        ZoneId zone = owner.zone();
        Target target = target(reminder, zone);
        Decision decision = ReminderRules.decide(reminder.state(), reminder.getRemindAt(), target.closed(), now, catchUpWindow);
        return switch (decision) {
            case WAIT -> Optional.empty();
            case SKIP_LATE -> skip(reminder, SkipReason.LATE, now);
            case SKIP_TARGET_CLOSED -> skip(reminder, SkipReason.TARGET_CLOSED, now);
            case SEND -> Optional.of(target.message(ReminderRules.lateNote(reminder.getRemindAt(), now)));
        };
    }

    /**
     * Ghi ket qua mot lan thu: trang thai moi theo {@link ReminderRules#afterAttempt} va mot dong nhat ky (gui duoc thi
     * luu noi dung tin, loi thi luu ly do). Nhac da bi xoa trong luc gui: nhat ky van ghi, khong gan nhac.
     *
     * @param text noi dung da gui, hoac null neu loi xay ra truoc khi co noi dung
     */
    @Transactional
    public void recordAttempt(Long reminderId, SendResult result, String text, Instant now) {
        Reminder reminder = reminders.findById(reminderId).orElse(null);
        if (reminder != null && reminder.getStatus() == ReminderStatus.PENDING) {
            reminder.apply(ReminderRules.afterAttempt(reminder.state(), result.result(), result.retryAfter(), now));
            reminders.save(reminder);
        }
        boolean delivered = result.result() == AttemptResult.DELIVERED;
        String message = delivered ? text : result.detail();
        writeLog(reminder, delivered ? NotificationStatus.SENT : NotificationStatus.FAILED,
                message == null || message.isBlank() ? UNKNOWN_ERROR : message, now);
    }

    private Optional<String> skip(Reminder reminder, SkipReason reason, Instant now) {
        reminder.apply(ReminderRules.skip(reminder.state(), reason, now));
        reminders.save(reminder);
        writeLog(reminder, NotificationStatus.SKIPPED, ReminderMessages.skipped(reason), now);
        return Optional.empty();
    }

    private void writeLog(Reminder reminder, NotificationStatus status, String message, Instant now) {
        NotificationLog log = new NotificationLog();
        if (reminder != null) {
            log.setReminderId(reminder.getId());
            log.setChannel(reminder.getChannel());
        }
        log.setStatus(status);
        log.setMessage(message);
        log.setSentAt(now);
        logs.save(log);
    }

    // ---- Dich cua nhac: da dong chua, va noi dung tin ----

    /** Dich da dong (R12, Xet luc gui) va cach dung noi dung tin khi biet do tre. */
    private record Target(boolean closed, Function<Optional<Duration>, String> messageBuilder) {

        String message(Optional<Duration> late) {
            return messageBuilder.apply(late);
        }
    }

    private Target target(Reminder reminder, ZoneId zone) {
        if (reminder.getTaskId() != null) {
            Task task = tasks.findById(reminder.getTaskId()).orElse(null);
            if (task == null) {
                return new Target(true, late -> "");
            }
            boolean closed = !task.getStatus().isOpen() || containerClosed(task.getProjectId());
            return new Target(closed, late -> ReminderMessages.forTask(
                    task.getTitle(),
                    task.getDueAt() == null ? null : EventTimes.toLocalDateTime(task.getDueAt(), zone),
                    task.getReminderNote(),
                    late));
        }
        CalendarEvent event = events.findById(reminder.getEventId()).orElse(null);
        if (event == null) {
            return new Target(true, late -> "");
        }
        return new Target(false, late -> ReminderMessages.forEvent(
                event.getTitle(),
                EventTimes.toLocalDateTime(event.getStartAt(), zone),
                event.isAllDay(),
                event.getReminderNote(),
                late));
    }

    /** Project chua task (neu co), hoac Goal chua Project do (neu co), khong con ACTIVE. Task o Inbox: khong dong. */
    private boolean containerClosed(Long projectId) {
        if (projectId == null) {
            return false;
        }
        Optional<Project> project = projects.findById(projectId);
        if (project.isEmpty()) {
            return false;
        }
        if (project.get().getStatus() != WorkStatus.ACTIVE) {
            return true;
        }
        Long goalId = project.get().getGoalId();
        return goalId != null
                && goals.findById(goalId).map(Goal::getStatus).filter(status -> status != WorkStatus.ACTIVE).isPresent();
    }
}
