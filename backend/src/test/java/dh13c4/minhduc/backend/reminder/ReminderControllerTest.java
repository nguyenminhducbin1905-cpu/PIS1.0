package dh13c4.minhduc.backend.reminder;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.AppUserRepository;
import dh13c4.minhduc.backend.work.ConflictCode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * API nhac viec va viec doi gio nhac theo dich (SRS R12). Chay trong transaction cua test, tu rollback. Gio nhac tuong
 * lai dung nam 2031; nhac FAILED, SKIPPED (do bo lap lich ghi o lat 5.3) duoc tao thang qua repository. Moc mong doi
 * tinh theo mui gio that cua tai khoan (app_user.timezone).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReminderControllerTest {

    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReminderRepository reminders;

    @Autowired
    private NotificationLogRepository logs;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private AppUserRepository users;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private ZoneId zone;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = ZoneId.of(users.findByUsername(adminUsername).orElseThrow().getTimezone());
    }

    // ---- Tao, xem, xoa ----

    @Test
    void createListAndDeleteAReminderOfATask() throws Exception {
        long taskId = saveTask(null, null);

        String body = api.post("/api/tasks/" + taskId + "/reminders", reminderJson("2031-03-20", "07:00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taskId").value(taskId))
                .andExpect(jsonPath("$.eventId").doesNotExist())
                .andExpect(jsonPath("$.date").value("2031-03-20"))
                .andExpect(jsonPath("$.time").value(startsWith("07:00")))
                .andExpect(jsonPath("$.remindAt").value(local("2031-03-20", "07:00").toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempts").value(0))
                .andExpect(jsonPath("$.finishedAt").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = JsonPath.<Number>read(body, "$.id").longValue();

        api.get("/api/tasks/" + taskId + "/reminders")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));

        api.delete("/api/reminders/" + id).andExpect(status().isNoContent());
        api.get("/api/tasks/" + taskId + "/reminders").andExpect(jsonPath("$.length()").value(0));
        api.delete("/api/reminders/" + id).andExpect(status().isNotFound());
    }

    @Test
    void createAndListAReminderOfAnEvent() throws Exception {
        long eventId = saveEvent(false, "2031-03-20", "05:00", "2031-03-20", "06:00");

        api.post("/api/events/" + eventId + "/reminders", reminderJson("2031-03-20", "04:45"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").value(eventId))
                .andExpect(jsonPath("$.taskId").doesNotExist());

        api.get("/api/events/" + eventId + "/reminders")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].time").value(startsWith("04:45")));
    }

    @Test
    void aReminderInThePastOrWithoutDateOrTimeIsRejected() throws Exception {
        long taskId = saveTask(null, null);

        api.post("/api/tasks/" + taskId + "/reminders", reminderJson("2020-01-01", "07:00"))
                .andExpect(status().isBadRequest());
        api.post("/api/tasks/" + taskId + "/reminders", "{\"date\":null,\"time\":\"07:00\"}")
                .andExpect(status().isBadRequest());
        api.post("/api/tasks/" + taskId + "/reminders", "{\"date\":\"2031-03-20\",\"time\":null}")
                .andExpect(status().isBadRequest());
        assertThat(reminders.findByTaskIdAndStatus(taskId, ReminderStatus.PENDING)).isEmpty();
    }

    @Test
    void anUnknownTargetIsNotFound() throws Exception {
        api.post("/api/tasks/" + UNKNOWN_ID + "/reminders", reminderJson("2031-03-20", "07:00"))
                .andExpect(status().isNotFound());
        api.post("/api/events/" + UNKNOWN_ID + "/reminders", reminderJson("2031-03-20", "07:00"))
                .andExpect(status().isNotFound());
        api.get("/api/tasks/" + UNKNOWN_ID + "/reminders").andExpect(status().isNotFound());
        api.get("/api/events/" + UNKNOWN_ID + "/reminders").andExpect(status().isNotFound());
    }

    @Test
    void includeSubtasksCountsTheRemindersThatDeletingTheParentWouldRemove() throws Exception {
        long parentId = saveTask(null, null);
        long childId = saveTask(parentId, null);
        api.post("/api/tasks/" + parentId + "/reminders", reminderJson("2031-03-20", "07:00"))
                .andExpect(status().isCreated());
        api.post("/api/tasks/" + childId + "/reminders", reminderJson("2031-03-21", "07:00"))
                .andExpect(status().isCreated());

        api.get("/api/tasks/" + parentId + "/reminders").andExpect(jsonPath("$.length()").value(1));
        api.get("/api/tasks/" + parentId + "/reminders?includeSubtasks=true")
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ---- Gui lai ----

    @Test
    void resendPutsAFailedReminderBackToPendingAndRefusesOthers() throws Exception {
        long taskId = saveTask(null, null);
        long id = saveFinished(taskId, Instant.now().minus(Duration.ofHours(30)), ReminderStatus.FAILED, null);

        api.post("/api/reminders/" + id + "/resend", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempts").value(0))
                .andExpect(jsonPath("$.nextAttemptAt").exists())
                .andExpect(jsonPath("$.finishedAt").doesNotExist());

        api.post("/api/reminders/" + id + "/resend", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ConflictCode.REMINDER_NOT_FAILED.name()));
        api.post("/api/reminders/" + UNKNOWN_ID + "/resend", null).andExpect(status().isNotFound());
    }

    @Test
    void bulkResendCoversOnlyTheCatchUpWindowAndStaleOnesCanBeDeleted() throws Exception {
        long taskId = saveTask(null, null);
        long recent = saveFinished(taskId, Instant.now().minus(Duration.ofHours(1)), ReminderStatus.FAILED, null);
        long stale = saveFinished(taskId, Instant.now().minus(Duration.ofHours(13)), ReminderStatus.FAILED, null);

        api.post("/api/reminders/resend-recent", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
        assertThat(reminders.findById(recent).orElseThrow().getStatus()).isEqualTo(ReminderStatus.PENDING);
        assertThat(reminders.findById(stale).orElseThrow().getStatus()).isEqualTo(ReminderStatus.FAILED);

        api.post("/api/reminders/delete-stale-failed", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
        assertThat(reminders.findById(stale)).isEmpty();
        assertThat(reminders.findById(recent)).isPresent();
    }

    // ---- Danh sach cho banner ----

    @Test
    void attentionListsFailedAndRecentLateSkipsOnly() throws Exception {
        long taskId = saveTask(null, null);
        Instant now = Instant.now();
        long failed = saveFinished(taskId, now.minus(Duration.ofHours(2)), ReminderStatus.FAILED, null);
        NotificationLog log = new NotificationLog();
        log.setReminderId(failed);
        log.setMessage("Forbidden: bot was blocked by the user");
        log.setStatus(NotificationStatus.FAILED);
        log.setSentAt(now.minus(Duration.ofHours(1)));
        logs.saveAndFlush(log);
        long lateRecent = saveFinished(taskId, now.minus(Duration.ofHours(20)), ReminderStatus.SKIPPED, SkipReason.LATE);
        saveFinishedAt(taskId, now.minus(Duration.ofHours(70)), now.minus(Duration.ofHours(49)), ReminderStatus.SKIPPED,
                SkipReason.LATE);
        saveFinished(taskId, now.minus(Duration.ofHours(2)), ReminderStatus.SKIPPED, SkipReason.TARGET_CLOSED);

        api.get("/api/reminders/attention")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.failed.length()").value(1))
                .andExpect(jsonPath("$.failed[0].reminder.id").value(failed))
                .andExpect(jsonPath("$.failed[0].targetTitle").value("zz-test-task"))
                .andExpect(jsonPath("$.failed[0].lastMessage").value("Forbidden: bot was blocked by the user"))
                .andExpect(jsonPath("$.failed[0].resendableInBulk").value(true))
                .andExpect(jsonPath("$.skippedLate.length()").value(1))
                .andExpect(jsonPath("$.skippedLate[0].reminder.id").value(lateRecent))
                .andExpect(jsonPath("$.skippedLate[0].reminder.skipReason").value("LATE"));
    }

    // ---- Doi gio nhac theo dich ----

    @Test
    void reschedulingATaskMovesPendingRemindersByDaysAndKeepsTheirTime() throws Exception {
        long taskId = saveTask(null, local("2031-03-20", "23:59"));
        long pending = savePending(taskId, null, local("2031-03-20", "07:00"));
        long sent = saveFinishedAt(taskId, local("2031-03-19", "07:00"), local("2031-03-19", "07:00"),
                ReminderStatus.SENT, null);

        // Han 23:59 sua thanh 10:00 cung ngay: nhac 07:00 giu nguyen (khong bi keo lui sang chieu hom truoc).
        api.put("/api/tasks/" + taskId + "/due-at", dueJson(local("2031-03-20", "10:00"))).andExpect(status().isOk());
        assertThat(remindAt(pending)).isEqualTo(local("2031-03-20", "07:00"));

        // Han doi sang ngay 22: nhac sang 07:00 ngay 22; nhac da gui khong doi.
        api.put("/api/tasks/" + taskId + "/due-at", dueJson(local("2031-03-22", "23:59"))).andExpect(status().isOk());
        assertThat(remindAt(pending)).isEqualTo(local("2031-03-22", "07:00"));
        assertThat(remindAt(sent)).isEqualTo(local("2031-03-19", "07:00"));

        // Bo han: nhac giu nguyen.
        api.put("/api/tasks/" + taskId + "/due-at", "{\"dueAt\":null}").andExpect(status().isOk());
        assertThat(remindAt(pending)).isEqualTo(local("2031-03-22", "07:00"));
    }

    @Test
    void movingATimedEventMovesItsRemindersByTheExactOffset() throws Exception {
        long eventId = saveEvent(false, "2031-03-20", "05:00", "2031-03-20", "06:00");
        long pending = savePending(null, eventId, local("2031-03-20", "04:45"));

        api.put("/api/events/" + eventId, eventJson(false, "2031-03-20", "06:00", "2031-03-20", "07:00"))
                .andExpect(status().isOk());

        assertThat(remindAt(pending)).isEqualTo(local("2031-03-20", "05:45"));
    }

    @Test
    void turningAnAllDayEventIntoATimedOneKeepsItsMorningReminder() throws Exception {
        long eventId = saveEvent(true, "2031-03-25", null, "2031-03-25", null);
        long pending = savePending(null, eventId, local("2031-03-25", "07:00"));

        // Ca ngay thanh co gio 05:00 cung ngay: nhac "07:00 ngay dien ra" khong thanh 12:00.
        api.put("/api/events/" + eventId, eventJson(false, "2031-03-25", "05:00", "2031-03-25", "06:00"))
                .andExpect(status().isOk());
        assertThat(remindAt(pending)).isEqualTo(local("2031-03-25", "07:00"));

        // Doi sang ca ngay hom sau: nhac sang 07:00 hom sau.
        api.put("/api/events/" + eventId, eventJson(true, "2031-03-26", null, "2031-03-26", null))
                .andExpect(status().isOk());
        assertThat(remindAt(pending)).isEqualTo(local("2031-03-26", "07:00"));
    }

    // ---- dueLocalDate cua task ----

    @Test
    void aTaskReportsItsDueDateInTheAccountTimeZone() throws Exception {
        // 06:30 ngay 20 theo gio tai khoan co the la ngay 19 theo UTC: dueLocalDate phai la ngay 20.
        long taskId = saveTask(null, local("2031-03-20", "06:30"));

        api.get("/api/tasks/" + taskId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueLocalDate").value("2031-03-20"));
    }

    // ---- Ham phu ----

    private Instant local(String date, String time) {
        return ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), zone).toInstant();
    }

    private long saveTask(Long parentTaskId, Instant dueAt) {
        Task task = TaskTestData.task(null, parentTaskId, TaskStatus.TODO, 0);
        task.setDueAt(dueAt);
        return tasks.saveAndFlush(task).getId();
    }

    private long saveEvent(boolean allDay, String startDate, String startTime, String endDate, String endTime) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle("zz-test-event");
        event.setAllDay(allDay);
        if (allDay) {
            event.setStartAt(local(startDate, "00:00"));
            event.setEndAt(local(endDate, "00:00").plus(Duration.ofDays(1)));
        } else {
            event.setStartAt(local(startDate, startTime));
            event.setEndAt(local(endDate, endTime));
        }
        return events.saveAndFlush(event).getId();
    }

    private long savePending(Long taskId, Long eventId, Instant remindAt) {
        Reminder reminder = new Reminder();
        reminder.setTaskId(taskId);
        reminder.setEventId(eventId);
        reminder.setRemindAt(remindAt);
        return reminders.saveAndFlush(reminder).getId();
    }

    /** Nhac da roi PENDING (thoa CHECK V6), ket thuc ngay sau gio nhac. */
    private long saveFinished(Long taskId, Instant remindAt, ReminderStatus status, SkipReason skipReason) {
        return saveFinishedAt(taskId, remindAt, remindAt.plus(Duration.ofMinutes(1)), status, skipReason);
    }

    private long saveFinishedAt(
            Long taskId, Instant remindAt, Instant finishedAt, ReminderStatus status, SkipReason skipReason) {
        Reminder reminder = new Reminder();
        reminder.setTaskId(taskId);
        reminder.setRemindAt(remindAt);
        reminder.apply(new ReminderRules.State(status, 1, null, finishedAt, skipReason));
        return reminders.saveAndFlush(reminder).getId();
    }

    private Instant remindAt(long reminderId) {
        return reminders.findById(reminderId).orElseThrow().getRemindAt();
    }

    private static String reminderJson(String date, String time) {
        return "{\"date\":\"" + date + "\",\"time\":\"" + time + "\"}";
    }

    private static String dueJson(Instant dueAt) {
        return "{\"dueAt\":\"" + dueAt + "\"}";
    }

    private static String eventJson(boolean allDay, String startDate, String startTime, String endDate, String endTime) {
        return "{\"title\":\"zz-test-event\",\"allDay\":" + allDay + ",\"startDate\":\"" + startDate
                + "\",\"endDate\":\"" + endDate + "\",\"startTime\":" + quoted(startTime) + ",\"endTime\":"
                + quoted(endTime) + "}";
    }

    private static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
