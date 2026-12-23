package dh13c4.minhduc.backend.reminder;

import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Nhac viec qua API (SRS R12): xem, tao, xoa, gui lai, danh sach cho banner, doi gio nhac khi doi han task hay doi gio
 * su kien, va nhac tu dong truoc han cua task. Moi luat (khi nao duoc gui lai, doi gio the nao) nam o
 * {@link ReminderRules}; moi quy doi gio dia phuong di qua {@link EventTimes} voi mui gio tai khoan. Viec GUI nhac thuoc
 * bo lap lich (lat 5.3), khong o day.
 */
@Service
public class ReminderService {

    /** Banner vang hien nhac bo qua vi qua gio trong khoang nay (R12). */
    static final Duration LATE_BANNER_WINDOW = Duration.ofHours(48);

    private final ReminderRepository reminders;
    private final NotificationLogRepository logs;
    private final TaskRepository tasks;
    private final CalendarEventRepository events;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;
    private final Duration catchUpWindow;

    public ReminderService(
            ReminderRepository reminders,
            NotificationLogRepository logs,
            TaskRepository tasks,
            CalendarEventRepository events,
            AccountTimeZone accountTimeZone,
            Clock clock,
            @Value("${app.reminder.catch-up-window}") Duration catchUpWindow) {
        this.reminders = reminders;
        this.logs = logs;
        this.tasks = tasks;
        this.events = events;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
        this.catchUpWindow = catchUpWindow;
    }

    // ---- Xem ----

    /** Nhac cua mot task; includeSubtasks thi gom ca nhac cua cac subtask (de hop xac nhan xoa task dem dung). */
    @Transactional(readOnly = true)
    public List<ReminderResponse> listForTask(Long taskId, boolean includeSubtasks) {
        Task task = findTask(taskId);
        List<Long> taskIds = new ArrayList<>();
        taskIds.add(task.getId());
        if (includeSubtasks) {
            tasks.findByParentTaskId(task.getId()).forEach(child -> taskIds.add(child.getId()));
        }
        return toResponses(reminders.findByTaskIdInOrderByRemindAtAscIdAsc(taskIds));
    }

    @Transactional(readOnly = true)
    public List<ReminderResponse> listForEvent(Long eventId) {
        CalendarEvent event = findEvent(eventId);
        return toResponses(reminders.findByEventIdOrderByRemindAtAscIdAsc(event.getId()));
    }

    /** Nhac can chu y cho hai banner: moi nhac FAILED, va nhac bo qua vi qua gio trong 48 gio qua. */
    @Transactional(readOnly = true)
    public ReminderAttentionResponse attention() {
        ZoneId zone = accountTimeZone.current();
        Instant now = clock.instant();
        List<ReminderAttentionItem> failed = reminders
                .findByStatusOrderByRemindAtDescIdDesc(ReminderStatus.FAILED).stream()
                .map(reminder -> attentionItem(
                        reminder, zone, ReminderRules.inBulkResendWindow(reminder.getRemindAt(), now, catchUpWindow)))
                .toList();
        List<ReminderAttentionItem> skippedLate = reminders
                .findByStatusAndSkipReasonAndFinishedAtAfterOrderByFinishedAtDescIdDesc(
                        ReminderStatus.SKIPPED, SkipReason.LATE, now.minus(LATE_BANNER_WINDOW))
                .stream()
                .map(reminder -> attentionItem(reminder, zone, false))
                .toList();
        return new ReminderAttentionResponse(failed, skippedLate);
    }

    // ---- Tao, xoa ----

    @Transactional
    public ReminderResponse createForTask(Long taskId, ReminderRequest request) {
        Task task = findTask(taskId);
        Reminder reminder = newReminder(request);
        reminder.setTaskId(task.getId());
        return ReminderResponse.from(reminders.saveAndFlush(reminder), accountTimeZone.current());
    }

    @Transactional
    public ReminderResponse createForEvent(Long eventId, ReminderRequest request) {
        CalendarEvent event = findEvent(eventId);
        Reminder reminder = newReminder(request);
        reminder.setEventId(event.getId());
        return ReminderResponse.from(reminders.saveAndFlush(reminder), accountTimeZone.current());
    }

    /** Xoa mot nhac; nhat ky gui cua no van giu (reminder_id ve NULL, A3). */
    @Transactional
    public void delete(Long id) {
        reminders.delete(findReminder(id));
    }

    // ---- Gui lai ----

    /** Gui lai mot nhac FAILED (ke ca da qua 12 gio); khong phai FAILED thi 409 REMINDER_NOT_FAILED. */
    @Transactional
    public ReminderResponse resend(Long id) {
        Reminder reminder = findReminder(id);
        reminder.apply(ReminderRules.resend(reminder.state(), clock.instant()));
        return ReminderResponse.from(reminders.saveAndFlush(reminder), accountTimeZone.current());
    }

    /** Gui lai hang loat: chi cac nhac FAILED con trong cua so gui bu (R12). */
    @Transactional
    public ReminderBulkResponse resendRecent() {
        Instant now = clock.instant();
        List<Reminder> recent = reminders.findByStatusOrderByRemindAtDescIdDesc(ReminderStatus.FAILED).stream()
                .filter(reminder -> ReminderRules.inBulkResendWindow(reminder.getRemindAt(), now, catchUpWindow))
                .toList();
        recent.forEach(reminder -> reminder.apply(ReminderRules.resend(reminder.state(), now)));
        reminders.saveAllAndFlush(recent);
        return new ReminderBulkResponse(recent.size());
    }

    /** Xoa hang loat cac nhac FAILED da qua cua so gui bu (giao dien hoi xac nhan kem so luong truoc khi goi). */
    @Transactional
    public ReminderBulkResponse deleteStaleFailed() {
        Instant now = clock.instant();
        List<Reminder> stale = reminders.findByStatusOrderByRemindAtDescIdDesc(ReminderStatus.FAILED).stream()
                .filter(reminder -> !ReminderRules.inBulkResendWindow(reminder.getRemindAt(), now, catchUpWindow))
                .toList();
        reminders.deleteAll(stale);
        reminders.flush();
        return new ReminderBulkResponse(stale.size());
    }

    // ---- Theo dich (goi tu TaskService.create, reschedule va EventService.update, cung transaction) ----

    /**
     * Doi han task: cac nhac gio tuyet doi PENDING doi theo so ngay chenh lech, giu gio trong ngay; nhac tu dong tinh
     * lai theo han moi (R12).
     */
    @Transactional
    public void shiftForTaskDue(Long taskId, Instant oldDueAt, Instant newDueAt, ZoneId zone) {
        List<Reminder> pending =
                reminders.findByTaskIdAndStatusAndMinutesBeforeDueIsNull(taskId, ReminderStatus.PENDING);
        pending.forEach(reminder -> reminder.setRemindAt(
                ReminderRules.shiftForTaskDue(reminder.getRemindAt(), oldDueAt, newDueAt, zone)));
        reminders.saveAllAndFlush(pending);
        syncAutoReminder(taskId, newDueAt);
    }

    /**
     * Nhac tu dong truoc han theo dung han hien tai cua task (R12): goi khi tao task va moi lan doi han. Nhac cua han cu
     * dang PENDING thi xoa; da roi PENDING thi giu lam lich su nhu nhac thuong. Roi tao nhac moi neu chua qua gio.
     */
    @Transactional
    public void syncAutoReminder(Long taskId, Instant dueAt) {
        reminders.findByTaskIdAndMinutesBeforeDueIsNotNull(taskId).ifPresent(old -> {
            if (old.getStatus() == ReminderStatus.PENDING) {
                reminders.delete(old);
            } else {
                old.setMinutesBeforeDue(null);
            }
            // Ghi ngay: INSERT ben duoi chay lien (khoa IDENTITY), DELETE hay UPDATE con cho flush thi se cham chi muc
            // duy nhat.
            reminders.flush();
        });
        ReminderRules.autoRemindAt(dueAt, clock.instant()).ifPresent(remindAt -> {
            Reminder reminder = pendingAt(remindAt);
            reminder.setTaskId(taskId);
            reminder.setMinutesBeforeDue(ReminderRules.AUTO_MINUTES_BEFORE_DUE);
            reminders.saveAndFlush(reminder);
        });
    }

    /** Doi gio hoac kieu su kien: cac nhac PENDING doi theo luat cua {@link ReminderRules#shiftForEvent}. */
    @Transactional
    public void shiftForEvent(
            Long eventId, Instant oldStartAt, boolean oldAllDay, Instant newStartAt, boolean newAllDay, ZoneId zone) {
        if (oldStartAt.equals(newStartAt) && oldAllDay == newAllDay) {
            return;
        }
        List<Reminder> pending = reminders.findByEventIdAndStatus(eventId, ReminderStatus.PENDING);
        pending.forEach(reminder -> reminder.setRemindAt(ReminderRules.shiftForEvent(
                reminder.getRemindAt(), oldStartAt, oldAllDay, newStartAt, newAllDay, zone)));
        reminders.saveAllAndFlush(pending);
    }

    // ---- Ham phu ----

    /** Gio nhac tu ngay gio dia phuong; da qua (hoac dung bay gio) thi 400. */
    private Reminder newReminder(ReminderRequest request) {
        // PostgreSQL luu toi micro giay: cat de gia tri tra ve khop gia tri se doc lai tu DB.
        Instant remindAt = EventTimes.toInstant(request.date(), request.time(), accountTimeZone.current())
                .truncatedTo(ChronoUnit.MICROS);
        if (!remindAt.isAfter(clock.instant())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gio nhac da qua");
        }
        return pendingAt(remindAt);
    }

    private static Reminder pendingAt(Instant remindAt) {
        Reminder reminder = new Reminder();
        reminder.setRemindAt(remindAt);
        reminder.apply(ReminderRules.State.pending());
        return reminder;
    }

    private ReminderAttentionItem attentionItem(Reminder reminder, ZoneId zone, boolean resendableInBulk) {
        String lastMessage = logs.findFirstByReminderIdOrderBySentAtDescIdDesc(reminder.getId())
                .map(NotificationLog::getMessage)
                .orElse(null);
        return new ReminderAttentionItem(
                ReminderResponse.from(reminder, zone), targetTitle(reminder), lastMessage, resendableInBulk);
    }

    private String targetTitle(Reminder reminder) {
        if (reminder.getTaskId() != null) {
            return tasks.findById(reminder.getTaskId()).map(Task::getTitle).orElse("");
        }
        return events.findById(reminder.getEventId()).map(CalendarEvent::getTitle).orElse("");
    }

    private List<ReminderResponse> toResponses(List<Reminder> found) {
        ZoneId zone = accountTimeZone.current();
        return found.stream().map(reminder -> ReminderResponse.from(reminder, zone)).toList();
    }

    private Reminder findReminder(Long id) {
        return reminders.findById(id).orElseThrow(() -> notFound("Khong tim thay nhac viec " + id));
    }

    private Task findTask(Long id) {
        return tasks.findById(id).orElseThrow(() -> notFound("Khong tim thay task " + id));
    }

    private CalendarEvent findEvent(Long id) {
        return events.findById(id).orElseThrow(() -> notFound("Khong tim thay su kien " + id));
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
