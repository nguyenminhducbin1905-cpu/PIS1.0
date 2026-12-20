package dh13c4.minhduc.backend.today;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.AppUserRepository;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * API trang Hom nay qua DB that pis_test (SRS T1 den T8). Dong ho co dinh o nam 2032 (@Primary trong cau hinh long ben
 * trong) de du lieu cua test khong lan voi du lieu khac; chay trong transaction cua test, tu rollback. Chi kiem cac task
 * do test tao (theo id), vi pis_test co the con du lieu cua test khac.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TodayControllerTest {

    /** Thu Tu 14/07/2032, 03:00 UTC (10:00 gio Viet Nam). */
    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private GoalRepository goals;

    @Autowired
    private AppUserRepository users;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private ZoneId zone;
    private LocalDate today;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = ZoneId.of(users.findByUsername(adminUsername).orElseThrow().getTimezone());
        today = LocalDate.ofInstant(NOW, zone);
    }

    @Test
    void answersWithTheAccountDateAndTime() throws Exception {
        api.get("/api/today")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value(zone.getId()))
                .andExpect(jsonPath("$.today").value(today.toString()))
                .andExpect(jsonPath("$.now").value(startsWith(LocalTime.ofInstant(NOW, zone).toString())));
    }

    @Test
    void placesEachTaskOnceInTheRightSection() throws Exception {
        long blocker = save(task(null, TaskStatus.TODO, null));
        Task overdueTask = task(null, TaskStatus.TODO, NOW.minus(Duration.ofHours(1)));
        overdueTask.setBlockedByTaskId(blocker);
        long overdue = save(overdueTask);
        long dueToday = save(task(null, TaskStatus.TODO, local(today, "23:59")));
        long parent = save(task(null, TaskStatus.TODO, local(today.plusDays(3), "23:59")));
        long inheriting = save(task(parent, TaskStatus.TODO, null));
        long inProgress = save(task(null, TaskStatus.IN_PROGRESS, null));
        long farTodo = save(task(null, TaskStatus.TODO, local(today.plusDays(8), "00:00")));
        long closedProject = archivedProject();
        Task hidden = task(null, TaskStatus.TODO, NOW.minus(Duration.ofHours(2)));
        hidden.setProjectId(closedProject);
        long inClosedProject = save(hidden);

        String body = api.get("/api/today").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(ids(body, "$.overdue[*].task.id")).contains(overdue).doesNotContain(inClosedProject);
        assertThat(ids(body, "$.dueToday[*].task.id")).contains(dueToday);
        assertThat(ids(body, "$.inProgress[*].task.id")).contains(inProgress);
        List<Long> everywhere = allShownIds(body);
        assertThat(everywhere).doesNotContain(parent, blocker, farTodo, inClosedProject);
        assertThat(everywhere.stream().filter(id -> id == overdue)).hasSize(1);

        // Task bi chan van hien va van danh Xong duoc: chi co co hien thi (lat C).
        assertThat(JsonPath.<List<Boolean>>read(body, "$.overdue[?(@.task.id == " + overdue + ")].task.blocked"))
                .containsExactly(true);
        assertThat(JsonPath.<List<Boolean>>read(body, "$.overdue[?(@.task.id == " + overdue + ")].overdue"))
                .containsExactly(true);

        // Subtask khong co han ke thua han cua task cha (T4), nam o ngay cua han do.
        String day = today.plusDays(3).toString();
        assertThat(ids(body, "$.nextDays[?(@.date == '" + day + "')].tasks[*].task.id")).contains(inheriting);
        String inherited = "$.nextDays[*].tasks[?(@.task.id == " + inheriting + ")]";
        assertThat(JsonPath.<List<String>>read(body, inherited + ".dueSource")).containsExactly("PARENT");
        assertThat(JsonPath.<List<String>>read(body, inherited + ".effectiveDueDate")).containsExactly(day);
        assertThat(JsonPath.<List<String>>read(body, inherited + ".effectiveDueTime"))
                .singleElement().asString().startsWith("23:59");
        assertThat(JsonPath.<List<String>>read(body, inherited + ".parentTitle")).containsExactly("zz-test-task");
    }

    @Test
    void taskLinkedToTodaysEventIsShownInsideTheEventOnly() throws Exception {
        long linked = save(task(null, TaskStatus.TODO, NOW.minus(Duration.ofDays(1))));
        long done = save(task(null, TaskStatus.DONE, null));
        // Su kien qua nua dem tu hom qua van la su kien hom nay (E6).
        long overnight = saveEvent(local(today.minusDays(1), "23:00"), local(today, "01:00"), linked);
        long morning = saveEvent(local(today, "05:00"), local(today, "07:00"), done);

        String body = api.get("/api/today").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        String overnightRow = "$.events[?(@.item.event.id == " + overnight + ")]";
        assertThat(ids(body, overnightRow + ".task.task.id")).containsExactly(linked);
        assertThat(JsonPath.<List<Boolean>>read(body, overnightRow + ".task.overdue")).containsExactly(true);
        assertThat(JsonPath.<List<Boolean>>read(body, overnightRow + ".item.continuesFromPreviousDay"))
                .containsExactly(true);
        assertThat(ids(body, "$.overdue[*].task.id")).doesNotContain(linked);

        String morningRow = "$.events[?(@.item.event.id == " + morning + ")]";
        assertThat(JsonPath.<List<Object>>read(body, morningRow + ".task")).isEmpty();
        assertThat(JsonPath.<List<String>>read(body, morningRow + ".linkedTaskStatus")).containsExactly("DONE");
    }

    @Test
    void countsLeavesDoneInTheLastSevenDays() throws Exception {
        long before = count();
        Task recent = task(null, TaskStatus.DONE, null);
        recent.setCompletedAt(NOW.minus(Duration.ofDays(1)));
        save(recent);
        Task old = task(null, TaskStatus.DONE, null);
        old.setCompletedAt(local(today.minusDays(7), "23:59"));
        save(old);

        assertThat(count()).isEqualTo(before + 1);
    }

    @Test
    void listsOnlyActiveGoals() throws Exception {
        long active = saveGoal(WorkStatus.ACTIVE);
        long archived = saveGoal(WorkStatus.ARCHIVED);

        String body = api.get("/api/today").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(ids(body, "$.activeGoals[*].id")).contains(active).doesNotContain(archived);
    }

    // ---- Ham phu ----

    private Instant local(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).atZone(zone).toInstant();
    }

    private static Task task(Long parentTaskId, TaskStatus status, Instant dueAt) {
        Task task = TaskTestData.task(null, parentTaskId, status, 30);
        task.setDueAt(dueAt);
        return task;
    }

    private long save(Task task) {
        return tasks.saveAndFlush(task).getId();
    }

    private long saveEvent(Instant startAt, Instant endAt, Long taskId) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle("zz-test-event");
        event.setAllDay(false);
        event.setStartAt(startAt);
        event.setEndAt(endAt);
        event.setTaskId(taskId);
        return events.saveAndFlush(event).getId();
    }

    private long archivedProject() {
        Project project = new Project();
        project.setName("zz-test-project");
        project.setStatus(WorkStatus.ARCHIVED);
        return projects.saveAndFlush(project).getId();
    }

    private long saveGoal(WorkStatus status) {
        Goal goal = new Goal();
        goal.setName("zz-test-goal");
        goal.setStatus(status);
        return goals.saveAndFlush(goal).getId();
    }

    private long count() throws Exception {
        String body = api.get("/api/today").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.doneLast7Days").longValue();
    }

    private static List<Long> ids(String body, String path) {
        return JsonPath.<List<Number>>read(body, path).stream().map(Number::longValue).toList();
    }

    private static List<Long> allShownIds(String body) {
        return Stream.of(
                        ids(body, "$.events[*].task.task.id"),
                        ids(body, "$.overdue[*].task.id"),
                        ids(body, "$.dueToday[*].task.id"),
                        ids(body, "$.nextDays[*].tasks[*].task.id"),
                        ids(body, "$.inProgress[*].task.id"))
                .flatMap(List::stream)
                .toList();
    }

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }
}
