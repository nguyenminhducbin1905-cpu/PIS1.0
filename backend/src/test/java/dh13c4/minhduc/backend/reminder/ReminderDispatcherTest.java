package dh13c4.minhduc.backend.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.AppUserRepository;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bo lap lich nhac viec qua DB that pis_test (SRS R12). Goi thang {@link ReminderDispatcher#dispatchDue} voi "bay gio"
 * co dinh (bo lap lich that tat trong test) va mot kenh gui gia theo kich ban. Chay trong transaction cua test nen moi
 * buoc CSDL nhap vao transaction do va tu rollback; tach transaction that chi co khi chay app.
 * Gioi han 2 nhac moi vong de thu duoc gioi han ma khong can nhieu du lieu. Kenh gia nam o @TestConfiguration long
 * ben trong (Spring Boot tu nhan, dung THEM vao cau hinh chinh) va la @Primary nen thay kenh log.
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = "app.reminder.batch-size=2")
class ReminderDispatcherTest {

    @Autowired
    private ReminderDispatcher dispatcher;

    @Autowired
    private ScriptedSender sender;

    @Autowired
    private ReminderScanStatus scanStatus;

    @Autowired
    private ReminderRepository reminders;

    @Autowired
    private NotificationLogRepository logs;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private GoalRepository goals;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private AppUserRepository users;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    private ZoneId zone;

    @BeforeEach
    void setUp() {
        sender.reset();
        zone = ZoneId.of(users.findByUsername(adminUsername).orElseThrow().getTimezone());
    }

    // ---- Gui dung gio, chua toi gio, gui bu, qua cua so ----

    @Test
    void aDueReminderIsSentOnceAndLogged() {
        long taskId = saveTask(null, TaskStatus.TODO, at("2031-03-20", "23:59"));
        long id = saveReminder(taskId, null, at("2031-03-20", "07:00"));

        dispatcher.dispatchDue(at("2031-03-20", "07:00"));

        assertThat(sender.sent).containsExactly("Thưa cậu, đừng quên: zz-test-task\nHạn: 23:59 20/03/2031");
        Reminder sent = reminders.findById(id).orElseThrow();
        assertThat(sent.getStatus()).isEqualTo(ReminderStatus.SENT);
        assertThat(sent.getAttempts()).isEqualTo(1);
        assertThat(sent.getFinishedAt()).isEqualTo(at("2031-03-20", "07:00"));
        assertThat(logsOf(id)).extracting(NotificationLog::getStatus).containsExactly(NotificationStatus.SENT);
        assertThat(logsOf(id).get(0).getMessage()).isEqualTo(sender.sent.get(0));

        dispatcher.dispatchDue(at("2031-03-20", "07:01"));
        assertThat(sender.sent).hasSize(1);
    }

    @Test
    void aReminderThatIsNotDueYetIsLeftAlone() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));

        dispatcher.dispatchDue(at("2031-03-20", "06:59"));

        assertThat(sender.sent).isEmpty();
        assertThat(reminders.findById(id).orElseThrow().getStatus()).isEqualTo(ReminderStatus.PENDING);
    }

    @Test
    void aLateReminderInsideTheWindowIsSentWithTheDelay() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));

        dispatcher.dispatchDue(at("2031-03-20", "10:00"));

        assertThat(sender.sent).containsExactly("Thưa cậu, đừng quên: zz-test-task\n(Trễ 3 giờ)");
        assertThat(reminders.findById(id).orElseThrow().getStatus()).isEqualTo(ReminderStatus.SENT);
    }

    @Test
    void aReminderLateBeyondTheWindowIsSkippedAsLate() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));

        dispatcher.dispatchDue(at("2031-03-20", "20:00"));

        assertThat(sender.sent).isEmpty();
        Reminder skipped = reminders.findById(id).orElseThrow();
        assertThat(skipped.getStatus()).isEqualTo(ReminderStatus.SKIPPED);
        assertThat(skipped.getSkipReason()).isEqualTo(SkipReason.LATE);
        assertThat(logsOf(id)).extracting(NotificationLog::getStatus).containsExactly(NotificationStatus.SKIPPED);
    }

    // ---- Dich da dong ----

    @Test
    void remindersOfClosedWorkAreSkippedAsTargetClosed() {
        Instant remindAt = at("2031-03-20", "07:00");
        long doneTask = saveReminder(saveTask(null, TaskStatus.DONE, null), null, remindAt);
        long archivedProject = saveReminder(
                saveTask(saveProject(WorkStatus.ARCHIVED, null), TaskStatus.TODO, null), null, remindAt);

        dispatcher.dispatchDue(remindAt);

        long completedGoal = saveReminder(
                saveTask(saveProject(WorkStatus.ACTIVE, saveGoal(WorkStatus.COMPLETED)), TaskStatus.TODO, null),
                null, remindAt);
        dispatcher.dispatchDue(remindAt);

        assertThat(sender.sent).isEmpty();
        for (long id : List.of(doneTask, archivedProject, completedGoal)) {
            Reminder skipped = reminders.findById(id).orElseThrow();
            assertThat(skipped.getStatus()).isEqualTo(ReminderStatus.SKIPPED);
            assertThat(skipped.getSkipReason()).isEqualTo(SkipReason.TARGET_CLOSED);
        }
    }

    // ---- Loi gui ----

    @Test
    void transientErrorsAreRetriedThenFail() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));
        for (int i = 0; i < 4; i++) {
            sender.script.add(SendResult.transientError("Lỗi mạng", null));
        }

        dispatcher.dispatchDue(at("2031-03-20", "07:00"));
        assertThat(reminders.findById(id).orElseThrow().getNextAttemptAt()).isEqualTo(at("2031-03-20", "07:01"));

        dispatcher.dispatchDue(at("2031-03-20", "07:00:30"));
        assertThat(sender.sent).hasSize(1);

        dispatcher.dispatchDue(at("2031-03-20", "07:01"));
        dispatcher.dispatchDue(at("2031-03-20", "07:05"));
        dispatcher.dispatchDue(at("2031-03-20", "07:15"));

        Reminder failed = reminders.findById(id).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(ReminderStatus.FAILED);
        assertThat(failed.getAttempts()).isEqualTo(4);
        assertThat(sender.sent).hasSize(4);
        assertThat(logsOf(id)).hasSize(4).allSatisfy(log -> {
            assertThat(log.getStatus()).isEqualTo(NotificationStatus.FAILED);
            assertThat(log.getMessage()).isEqualTo("Lỗi mạng");
        });
    }

    @Test
    void aPermanentErrorFailsAtOnce() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));
        sender.script.add(SendResult.permanentError("Forbidden: bot was blocked by the user"));

        dispatcher.dispatchDue(at("2031-03-20", "07:00"));

        Reminder failed = reminders.findById(id).orElseThrow();
        assertThat(failed.getStatus()).isEqualTo(ReminderStatus.FAILED);
        assertThat(failed.getAttempts()).isEqualTo(1);
        assertThat(logsOf(id).get(0).getMessage()).isEqualTo("Forbidden: bot was blocked by the user");
    }

    @Test
    void anUnexpectedErrorCountsAsAnAttemptAndDoesNotStopTheNextReminder() {
        long taskId = saveTask(null, TaskStatus.TODO, null);
        long first = saveReminder(taskId, null, at("2031-03-20", "06:59"));
        long second = saveReminder(taskId, null, at("2031-03-20", "07:00"));
        sender.script.add(new IllegalStateException("hong"));

        dispatcher.dispatchDue(at("2031-03-20", "07:00"));

        Reminder broken = reminders.findById(first).orElseThrow();
        assertThat(broken.getStatus()).isEqualTo(ReminderStatus.PENDING);
        assertThat(broken.getAttempts()).isEqualTo(1);
        assertThat(broken.getNextAttemptAt()).isEqualTo(at("2031-03-20", "07:01"));
        assertThat(logsOf(first).get(0).getMessage()).isEqualTo("Lỗi nội bộ: IllegalStateException");
        assertThat(reminders.findById(second).orElseThrow().getStatus()).isEqualTo(ReminderStatus.SENT);
        assertThat(scanStatus.lastSuccessfulScan()).contains(at("2031-03-20", "07:00"));
    }

    // ---- Gioi han moi vong, gui lai, su kien, nhac bi xoa ----

    @Test
    void eachScanHandlesAtMostTheBatchSizeEarliestFirst() {
        long taskId = saveTask(null, TaskStatus.TODO, null);
        long earliest = saveReminder(taskId, null, at("2031-03-20", "06:58"));
        long middle = saveReminder(taskId, null, at("2031-03-20", "06:59"));
        long latest = saveReminder(taskId, null, at("2031-03-20", "07:00"));

        dispatcher.dispatchDue(at("2031-03-20", "07:00"));

        assertThat(reminders.findById(earliest).orElseThrow().getStatus()).isEqualTo(ReminderStatus.SENT);
        assertThat(reminders.findById(middle).orElseThrow().getStatus()).isEqualTo(ReminderStatus.SENT);
        assertThat(reminders.findById(latest).orElseThrow().getStatus()).isEqualTo(ReminderStatus.PENDING);

        dispatcher.dispatchDue(at("2031-03-20", "07:01"));
        assertThat(reminders.findById(latest).orElseThrow().getStatus()).isEqualTo(ReminderStatus.SENT);
    }

    @Test
    void aResentReminderCarriesTheDelayFromItsOriginalTime() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));
        Reminder reminder = reminders.findById(id).orElseThrow();
        reminder.apply(new ReminderRules.State(ReminderStatus.FAILED, 4, null, at("2031-03-20", "07:15"), null));
        reminder.apply(ReminderRules.resend(reminder.state(), at("2031-03-20", "20:00")));
        reminders.saveAndFlush(reminder);

        dispatcher.dispatchDue(at("2031-03-20", "20:00"));

        assertThat(sender.sent).containsExactly("Thưa cậu, đừng quên: zz-test-task\n(Trễ 13 giờ)");
        assertThat(reminders.findById(id).orElseThrow().getStatus()).isEqualTo(ReminderStatus.SENT);
    }

    @Test
    void anAllDayEventReminderShowsTheDay() {
        long allDay = saveEvent(true, at("2031-03-25", "00:00"));
        saveReminder(null, allDay, at("2031-03-25", "07:00"));

        dispatcher.dispatchDue(at("2031-03-25", "07:00"));

        assertThat(sender.sent).containsExactly("Thưa cậu, có lịch: zz-test-event\nCả ngày 25/03/2031");
    }

    @Test
    void aTimedEventReminderIsSentWithItsStartTime() {
        long timed = saveEvent(false, at("2031-03-20", "05:00"));
        saveReminder(null, timed, at("2031-03-20", "04:45"));

        dispatcher.dispatchDue(at("2031-03-20", "04:45"));

        assertThat(sender.sent).containsExactly("Thưa cậu, có lịch: zz-test-event\nBắt đầu: 05:00 20/03/2031");
    }

    /** Loi dan (R13) cua task va cua su kien deu di kem tin nhac; mo ta thi khong bao gio. */
    @Test
    void theReminderCarriesTheNoteButNeverTheDescription() {
        long timed = saveEvent(false, at("2031-03-20", "05:00"));
        CalendarEvent event = events.findById(timed).orElseThrow();
        event.setReminderNote("mang giay");
        event.setDescription("MO TA RIENG");
        events.saveAndFlush(event);
        saveReminder(null, timed, at("2031-03-20", "04:45"));
        long taskId = saveTask(null, TaskStatus.TODO, null);
        Task task = tasks.findById(taskId).orElseThrow();
        task.setReminderNote("kem anh");
        task.setDescription("MO TA RIENG");
        tasks.saveAndFlush(task);
        saveReminder(taskId, null, at("2031-03-20", "04:46"));

        dispatcher.dispatchDue(at("2031-03-20", "04:46"));

        assertThat(sender.sent).hasSize(2).noneMatch(text -> text.contains("MO TA"));
        assertThat(sender.sent.getFirst()).endsWith("\nDặn: mang giay");
        assertThat(sender.sent.getLast()).endsWith("\nDặn: kem anh");
    }

    @Test
    void aReminderDeletedWhileSendingStillLeavesALogLine() {
        long id = saveReminder(saveTask(null, TaskStatus.TODO, null), null, at("2031-03-20", "07:00"));
        long logsBefore = logs.count();
        sender.onSend = () -> {
            reminders.deleteById(id);
            reminders.flush();
        };

        dispatcher.dispatchDue(at("2031-03-20", "07:00"));

        assertThat(reminders.findById(id)).isEmpty();
        assertThat(logs.count()).isEqualTo(logsBefore + 1);
        assertThat(logs.findAll()).anySatisfy(log -> {
            assertThat(log.getReminderId()).isNull();
            assertThat(log.getStatus()).isEqualTo(NotificationStatus.SENT);
            assertThat(log.getMessage()).isEqualTo("Thưa cậu, đừng quên: zz-test-task");
        });
    }

    // ---- Ham phu ----

    private Instant at(String date, String time) {
        return ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), zone).toInstant();
    }

    private long saveTask(Long projectId, TaskStatus status, Instant dueAt) {
        Task task = TaskTestData.task(projectId, null, status, 0);
        task.setDueAt(dueAt);
        return tasks.saveAndFlush(task).getId();
    }

    private long saveProject(WorkStatus status, Long goalId) {
        Project project = new Project();
        project.setName("zz-test-project");
        project.setGoalId(goalId);
        project.setStatus(status);
        return projects.saveAndFlush(project).getId();
    }

    private long saveGoal(WorkStatus status) {
        Goal goal = new Goal();
        goal.setName("zz-test-goal");
        goal.setStatus(status);
        if (status == WorkStatus.COMPLETED) {
            goal.setCompletedAt(Instant.now());
        }
        return goals.saveAndFlush(goal).getId();
    }

    private long saveEvent(boolean allDay, Instant startAt) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle("zz-test-event");
        event.setAllDay(allDay);
        event.setStartAt(startAt);
        event.setEndAt(startAt.plus(allDay ? Duration.ofDays(1) : Duration.ofHours(1)));
        return events.saveAndFlush(event).getId();
    }

    private long saveReminder(Long taskId, Long eventId, Instant remindAt) {
        Reminder reminder = new Reminder();
        reminder.setTaskId(taskId);
        reminder.setEventId(eventId);
        reminder.setRemindAt(remindAt);
        return reminders.saveAndFlush(reminder).getId();
    }

    private List<NotificationLog> logsOf(long reminderId) {
        return logs.findAll().stream()
                .filter(log -> Long.valueOf(reminderId).equals(log.getReminderId()))
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .toList();
    }

    // ---- Kenh gui gia theo kich ban ----

    /** Ghi lai moi tin; tra ket qua theo kich ban (het kich ban thi gui duoc); phan tu la RuntimeException thi nem. */
    static class ScriptedSender implements NotificationSender {

        final List<String> sent = new ArrayList<>();
        final Deque<Object> script = new ArrayDeque<>();
        Runnable onSend;

        @Override
        public SendResult send(String text) {
            sent.add(text);
            if (onSend != null) {
                onSend.run();
            }
            Object next = script.poll();
            if (next instanceof RuntimeException error) {
                throw error;
            }
            return next == null ? SendResult.delivered() : (SendResult) next;
        }

        void reset() {
            sent.clear();
            script.clear();
            onSend = null;
        }
    }

    @TestConfiguration
    static class ScriptedSenderConfig {

        @Bean
        @Primary
        ScriptedSender scriptedSender() {
            return new ScriptedSender();
        }
    }
}
