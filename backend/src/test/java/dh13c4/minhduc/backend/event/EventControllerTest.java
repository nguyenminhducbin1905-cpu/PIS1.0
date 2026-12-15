package dh13c4.minhduc.backend.event;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.AppUserRepository;
import jakarta.persistence.EntityManager;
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
 * API su kien lich (SRS E1 den E6). Chay trong transaction cua test, tu rollback. Ngay thu nam 2031 de khong lan voi
 * su kien that trong DB dev. Moc mong doi tinh theo mui gio that cua tai khoan (app_user.timezone).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EventControllerTest {

    private static final String BASE = "/api/events";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private AppUserRepository users;

    @Autowired
    private EntityManager entityManager;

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

    // ---- CRUD va quy doi ----

    @Test
    void createReadUpdateAndDeleteAnEvent() throws Exception {
        long id = create(json("zz-test-hop", null, null, false, "2031-03-20", "2031-03-20", "09:00", "10:30"));

        api.get(BASE + "/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("zz-test-hop"))
                .andExpect(jsonPath("$.allDay").value(false))
                .andExpect(jsonPath("$.startDate").value("2031-03-20"))
                .andExpect(jsonPath("$.startTime").value(startsWith("09:00")))
                .andExpect(jsonPath("$.endTime").value(startsWith("10:30")))
                .andExpect(jsonPath("$.startAt").value(instant("2031-03-20", "09:00")));

        // Doi thanh su kien ca ngay 20 den 22: khong con gio, moc la nua dem dia phuong.
        api.put(BASE + "/" + id, json("zz-test-hop", null, null, true, "2031-03-20", "2031-03-22", null, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allDay").value(true))
                .andExpect(jsonPath("$.endDate").value("2031-03-22"))
                .andExpect(jsonPath("$.startTime").doesNotExist())
                .andExpect(jsonPath("$.startAt").value(instant("2031-03-20", "00:00")))
                .andExpect(jsonPath("$.endAt").value(instant("2031-03-23", "00:00")));

        api.delete(BASE + "/" + id).andExpect(status().isNoContent());
        api.get(BASE + "/" + id).andExpect(status().isNotFound());
    }

    @Test
    void aSingleDayAllDayEventIsReadBackExactlyAsSent() throws Exception {
        long id = create(json("zz-test-ca-ngay", null, null, true, "2031-03-20", "2031-03-20", null, null));

        api.get(BASE + "/" + id)
                .andExpect(jsonPath("$.startDate").value("2031-03-20"))
                .andExpect(jsonPath("$.endDate").value("2031-03-20"))
                .andExpect(jsonPath("$.startAt").value(instant("2031-03-20", "00:00")))
                .andExpect(jsonPath("$.endAt").value(instant("2031-03-21", "00:00")));
    }

    @Test
    void invalidTimesAndFieldsAreBadRequests() throws Exception {
        // Ngay ket thuc truoc ngay bat dau.
        api.post(BASE, json("zz-test", null, null, true, "2031-03-21", "2031-03-20", null, null))
                .andExpect(status().isBadRequest());
        // Ca ngay ma co gio.
        api.post(BASE, json("zz-test", null, null, true, "2031-03-20", "2031-03-20", "09:00", null))
                .andExpect(status().isBadRequest());
        // Co gio ma thieu gio ket thuc.
        api.post(BASE, json("zz-test", null, null, false, "2031-03-20", "2031-03-20", "09:00", null))
                .andExpect(status().isBadRequest());
        // Gio ket thuc truoc gio bat dau.
        api.post(BASE, json("zz-test", null, null, false, "2031-03-20", "2031-03-20", "10:00", "09:00"))
                .andExpect(status().isBadRequest());
        // Tieu de rong.
        api.post(BASE, json("  ", null, null, true, "2031-03-20", "2031-03-20", null, null))
                .andExpect(status().isBadRequest());
        // Thieu allDay.
        api.post(BASE, "{\"title\":\"zz-test\",\"startDate\":\"2031-03-20\",\"endDate\":\"2031-03-20\"}")
                .andExpect(status().isBadRequest());
    }

    // ---- Lien ket Project va Task (SRS E4, E5) ----

    @Test
    void theProjectIsFilledFromTheTaskWhenMissing() throws Exception {
        long projectId = saveProject();
        long taskId = saveTask(projectId);

        long id = create(json("zz-test", null, taskId, true, "2031-03-20", "2031-03-20", null, null));

        api.get(BASE + "/" + id)
                .andExpect(jsonPath("$.taskId").value(taskId))
                .andExpect(jsonPath("$.projectId").value(projectId));
    }

    @Test
    void aProjectDifferentFromTheTasksProjectIsBadRequest() throws Exception {
        long taskProject = saveProject();
        long otherProject = saveProject();
        long taskId = saveTask(taskProject);
        long inboxTaskId = saveTask(null);

        api.post(BASE, json("zz-test", otherProject, taskId, true, "2031-03-20", "2031-03-20", null, null))
                .andExpect(status().isBadRequest());
        // Task o Inbox thi khong rang buoc Project cua su kien.
        api.post(BASE, json("zz-test", otherProject, inboxTaskId, true, "2031-03-20", "2031-03-20", null, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(otherProject));
    }

    @Test
    void unknownProjectOrTaskIsBadRequest() throws Exception {
        api.post(BASE, json("zz-test", UNKNOWN_ID, null, true, "2031-03-20", "2031-03-20", null, null))
                .andExpect(status().isBadRequest());
        api.post(BASE, json("zz-test", null, UNKNOWN_ID, true, "2031-03-20", "2031-03-20", null, null))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anEventKeepsItsProjectWhenItsTaskMovesOrIsDeleted() throws Exception {
        long firstProject = saveProject();
        long secondProject = saveProject();
        long taskId = saveTask(firstProject);
        long id = create(json("zz-test-giu", null, taskId, false, "2031-03-20", "2031-03-20", "09:00", "10:00"));

        // Task doi Project: su kien khong doi theo.
        Task task = tasks.findById(taskId).orElseThrow();
        task.setProjectId(secondProject);
        tasks.saveAndFlush(task);
        api.get(BASE + "/" + id).andExpect(jsonPath("$.projectId").value(firstProject));

        // Xoa task: su kien con, mat lien ket task, giu Project va tieu de.
        api.delete("/api/tasks/" + taskId).andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();
        api.get(BASE + "/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").doesNotExist())
                .andExpect(jsonPath("$.projectId").value(firstProject))
                .andExpect(jsonPath("$.title").value("zz-test-giu"));
    }

    @Test
    void deletingAProjectKeepsItsEvents() throws Exception {
        long projectId = saveProject();
        long id = create(json("zz-test", projectId, null, true, "2031-03-20", "2031-03-20", null, null));

        api.delete("/api/projects/" + projectId).andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();

        api.get(BASE + "/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").doesNotExist());
    }

    @Test
    void changingTheTaskStatusDoesNotTouchItsEvents() throws Exception {
        long taskId = saveTask(null);
        long id = create(json("zz-test", null, taskId, false, "2031-03-20", "2031-03-20", "09:00", "10:00"));

        api.post("/api/tasks/" + taskId + "/cancel", null).andExpect(status().isOk());
        api.get(BASE + "/" + id)
                .andExpect(jsonPath("$.taskId").value(taskId))
                .andExpect(jsonPath("$.startTime").value(startsWith("09:00")));

        api.post("/api/tasks/" + taskId + "/reopen", null).andExpect(status().isOk());
        api.put("/api/tasks/" + taskId + "/status", "{\"status\":\"DONE\"}").andExpect(status().isOk());
        api.get(BASE + "/" + id).andExpect(jsonPath("$.taskId").value(taskId));
    }

    @Test
    void listFiltersByTaskAndByProject() throws Exception {
        long projectId = saveProject();
        long taskId = saveTask(projectId);
        create(json("zz-test-1", null, taskId, true, "2031-03-20", "2031-03-20", null, null));
        create(json("zz-test-2", projectId, null, true, "2031-03-21", "2031-03-21", null, null));

        api.get(BASE + "?taskId=" + taskId)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("zz-test-1"));
        // Su kien 1 duoc dien Project tu task nen ca hai thuoc Project.
        api.get(BASE + "?projectId=" + projectId).andExpect(jsonPath("$.length()").value(2));
    }

    // ---- Agenda (SRS E6) ----

    @Test
    void agendaGroupsEventsByTheAccountsLocalDays() throws Exception {
        create(json("zz-test-a", null, null, false, "2031-03-20", "2031-03-20", "00:30", "01:30"));
        create(json("zz-test-b", null, null, false, "2031-03-20", "2031-03-21", "23:30", "01:00"));
        create(json("zz-test-c", null, null, true, "2031-03-20", "2031-03-22", null, null));

        api.get(BASE + "/agenda?from=2031-03-19&to=2031-03-23")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value(zone.getId()))
                .andExpect(jsonPath("$.from").value("2031-03-19"))
                .andExpect(jsonPath("$.to").value("2031-03-23"))
                .andExpect(jsonPath("$.days.length()").value(5))
                .andExpect(jsonPath("$.days[0].items.length()").value(0))
                // Ngay 20: ca ngay truoc, roi 00:30, roi 23:30 keo sang hom sau.
                .andExpect(jsonPath("$.days[1].date").value("2031-03-20"))
                .andExpect(jsonPath("$.days[1].items[*].event.title")
                        .value(contains("zz-test-c", "zz-test-a", "zz-test-b")))
                .andExpect(jsonPath("$.days[1].items[1].startTime").value(startsWith("00:30")))
                .andExpect(jsonPath("$.days[1].items[2].continuesToNextDay").value(true))
                // Ngay 21: ca ngay, roi phan con lai cua su kien qua dem.
                .andExpect(jsonPath("$.days[2].items[*].event.title").value(contains("zz-test-c", "zz-test-b")))
                .andExpect(jsonPath("$.days[2].items[1].continuesFromPreviousDay").value(true))
                .andExpect(jsonPath("$.days[2].items[1].endTime").value(startsWith("01:00")))
                .andExpect(jsonPath("$.days[3].items[*].event.title").value(contains("zz-test-c")))
                .andExpect(jsonPath("$.days[4].items.length()").value(0));
    }

    @Test
    void agendaRangeIsValidated() throws Exception {
        api.get(BASE + "/agenda?from=2031-03-20&to=2031-03-19").andExpect(status().isBadRequest());
        // 2031-01-01 den 2032-01-01 la 366 ngay (bao gom): duoc; them mot ngay la qua gioi han.
        api.get(BASE + "/agenda?from=2031-01-01&to=2032-01-01")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(366));
        api.get(BASE + "/agenda?from=2031-01-01&to=2032-01-02").andExpect(status().isBadRequest());
    }

    @Test
    void agendaDefaultsToTodayAndTheNextThirtyDays() throws Exception {
        LocalDate today = LocalDate.now(zone);

        api.get(BASE + "/agenda")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today").value(today.toString()))
                .andExpect(jsonPath("$.from").value(today.toString()))
                .andExpect(jsonPath("$.to").value(today.plusDays(30).toString()))
                .andExpect(jsonPath("$.days.length()").value(31));
    }

    @Test
    void requestsWithoutTokenAreUnauthorized() throws Exception {
        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(BASE + "/agenda")).andExpect(status().isUnauthorized());
    }

    // ---- Ham phu ----

    private long create(String json) throws Exception {
        String body = api.post(BASE, json)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private long saveProject() {
        Project project = new Project();
        project.setName("zz-test-project");
        return projects.saveAndFlush(project).getId();
    }

    private long saveTask(Long projectId) {
        return tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.TODO, 0)).getId();
    }

    /** Moc tuyet doi (dang JSON cua Instant) cua mot ngay gio dia phuong theo mui gio tai khoan. */
    private String instant(String date, String time) {
        return ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), zone).toInstant().toString();
    }

    /** Ten trong test toan ky tu ASCII, khong can escape. */
    private static String json(
            String title,
            Long projectId,
            Long taskId,
            boolean allDay,
            String startDate,
            String endDate,
            String startTime,
            String endTime) {
        return "{\"title\":\"" + title + "\",\"projectId\":" + projectId + ",\"taskId\":" + taskId
                + ",\"allDay\":" + allDay + ",\"startDate\":\"" + startDate + "\",\"endDate\":\"" + endDate
                + "\",\"startTime\":" + quoted(startTime) + ",\"endTime\":" + quoted(endTime) + "}";
    }

    private static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
