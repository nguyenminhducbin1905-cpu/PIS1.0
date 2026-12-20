package dh13c4.minhduc.backend.today;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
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
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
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
 * Han task tren agenda (SRS T11) qua DB that pis_test. Dong ho co dinh o nam 2032 nhu TodayControllerTest; chi kiem
 * task do test tao (theo id).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AgendaTasksControllerTest {

    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");

    @Autowired
    private MockMvc mockMvc;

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
    private LocalDate today;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = ZoneId.of(users.findByUsername(adminUsername).orElseThrow().getTimezone());
        today = LocalDate.ofInstant(NOW, zone);
    }

    @Test
    void agendaDaysCarryTheTasksDueThatDay() throws Exception {
        LocalDate dueDay = today.plusDays(2);
        long parent = save(task(null, TaskStatus.TODO, local(dueDay, "23:59")));
        long inheriting = save(task(parent, TaskStatus.TODO, null));
        long done = save(task(null, TaskStatus.DONE, local(dueDay, "10:00")));
        long linked = save(task(null, TaskStatus.TODO, local(dueDay, "20:00")));
        long event = saveEvent(local(dueDay, "18:00"), local(dueDay, "19:00"), linked);
        long overdue = save(task(null, TaskStatus.TODO, local(today.minusDays(1), "09:00")));

        String body = api.get("/api/events/agenda?from=" + today.minusDays(1) + "&to=" + today.plusDays(3))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String day = "$.days[?(@.date == '" + dueDay + "')]";
        assertThat(ids(body, day + ".tasks[*].task.task.id"))
                .contains(inheriting, linked)
                .doesNotContain(parent, done);
        assertThat(JsonPath.<List<String>>read(body, day + ".tasks[?(@.task.task.id == " + inheriting + ")].task.dueSource"))
                .containsExactly("PARENT");
        assertThat(ids(body, day + ".tasks[?(@.task.task.id == " + linked + ")].eventId")).containsExactly(event);
        assertThat(JsonPath.<List<Object>>read(body, day + ".tasks[?(@.task.task.id == " + inheriting + ")].eventId"))
                .isEmpty();

        // Task qua han chi o ngay han goc, khong lap lai vao hom nay.
        assertThat(ids(body, "$.days[?(@.date == '" + today.minusDays(1) + "')].tasks[*].task.task.id"))
                .contains(overdue);
        assertThat(ids(body, "$.days[?(@.date == '" + today + "')].tasks[*].task.task.id"))
                .doesNotContain(overdue);
        // Su kien cua ngay van nhu cu.
        assertThat(ids(body, day + ".items[*].event.id")).contains(event);
    }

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

    private static List<Long> ids(String body, String path) {
        return JsonPath.<List<Number>>read(body, path).stream().map(Number::longValue).toList();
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
