package dh13c4.minhduc.backend.project;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.work.WorkStatus;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Chay tren PostgreSQL dev trong transaction cua test, tu rollback sau moi ca (ten zz-test-*). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectControllerTest {

    private static final String BASE = "/api/projects";
    private static final String NAME = "zz-test-project";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GoalRepository goals;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private EntityManager entityManager;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private String authorization;

    @BeforeEach
    void login() throws Exception {
        authorization = authorizationHeader(mockMvc, adminUsername, adminPassword);
    }

    // ---- CRUD ----

    @Test
    void createReadUpdateDeleteFlow() throws Exception {
        long id = createProject(null, NAME);

        mockMvc.perform(authed(get(BASE + "/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(NAME))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.goalId").doesNotExist())
                .andExpect(jsonPath("$.progress").doesNotExist());

        mockMvc.perform(authed(get(BASE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '%s')]", NAME).isNotEmpty());

        mockMvc.perform(authed(put(BASE + "/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(null, NAME + "-2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(NAME + "-2"));

        mockMvc.perform(authed(delete(BASE + "/" + id))).andExpect(status().isNoContent());
        mockMvc.perform(authed(get(BASE + "/" + id))).andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsBadRequest() throws Exception {
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(null, "")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + NAME + "\",\"startDate\":\"2026-06-30\",\"dueDate\":\"2026-01-01\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdIsNotFound() throws Exception {
        mockMvc.perform(authed(get(BASE + "/" + UNKNOWN_ID))).andExpect(status().isNotFound());
        mockMvc.perform(authed(put(BASE + "/" + UNKNOWN_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(null, NAME)))
                .andExpect(status().isNotFound());
        mockMvc.perform(authed(delete(BASE + "/" + UNKNOWN_ID))).andExpect(status().isNotFound());
    }

    // ---- Goal (R7) ----

    @Test
    void listCanBeFilteredByGoal() throws Exception {
        long goalId = saveGoal(WorkStatus.ACTIVE);
        long inGoal = createProject(goalId, NAME);
        createProject(null, NAME + "-khac");

        mockMvc.perform(authed(get(BASE).param("goalId", String.valueOf(goalId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(inGoal))
                .andExpect(jsonPath("$[0].goalId").value(goalId));
    }

    @Test
    void unknownGoalIsBadRequest() throws Exception {
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(UNKNOWN_ID, NAME)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creatingAnOpenProjectInAClosedGoalIsConflict() throws Exception {
        long archivedGoal = saveGoal(WorkStatus.ARCHIVED);
        long completedGoal = saveGoal(WorkStatus.COMPLETED);

        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(archivedGoal, NAME)))
                .andExpect(status().isConflict());
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(completedGoal, NAME)))
                .andExpect(status().isConflict());
    }

    @Test
    void movingIntoAClosedGoalIsConflictButEditingInsideIsAllowed() throws Exception {
        long goalId = saveGoal(WorkStatus.ACTIVE);
        long insideId = createProject(goalId, NAME);
        long outsideId = createProject(null, NAME + "-ngoai");
        closeGoal(goalId);

        // Doi Project dang o san trong Goal da dong: sua noi dung van duoc.
        mockMvc.perform(authed(put(BASE + "/" + insideId)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(goalId, NAME + "-moi")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(NAME + "-moi"));

        // Dua Project dang mo tu ngoai vao Goal da dong: khong duoc.
        mockMvc.perform(authed(put(BASE + "/" + outsideId)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(goalId, NAME + "-ngoai")))
                .andExpect(status().isConflict());
    }

    @Test
    void reopeningAProjectWhoseGoalIsClosedIsConflict() throws Exception {
        long goalId = saveGoal(WorkStatus.ACTIVE);
        long projectId = createProject(goalId, NAME);
        mockMvc.perform(authed(post(BASE + "/" + projectId + "/complete"))).andExpect(status().isOk());
        closeGoal(goalId);

        mockMvc.perform(authed(post(BASE + "/" + projectId + "/reopen")))
                .andExpect(status().isConflict());

        // Khoi phuc Goal truoc (tu tren xuong) thi mo lai Project duoc.
        reopenGoal(goalId);
        mockMvc.perform(authed(post(BASE + "/" + projectId + "/reopen")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // ---- Trang thai (R8) ----

    @Test
    void completeIsBlockedWhileAnyTaskIsOpen() throws Exception {
        long projectId = createProject(null, NAME);
        Task open = tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.TODO, 0));
        tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.CANCELLED, 10));

        mockMvc.perform(authed(post(BASE + "/" + projectId + "/complete")))
                .andExpect(status().isConflict());

        // Task cuoi cung xong thi hoan thanh duoc.
        open.setStatus(TaskStatus.DONE);
        open.setProgress(100);
        open.setCompletedAt(Instant.now());
        tasks.saveAndFlush(open);

        mockMvc.perform(authed(post(BASE + "/" + projectId + "/complete")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").exists());
    }

    @Test
    void completeArchiveRestoreReopenFlow() throws Exception {
        long id = createProject(null, NAME);

        mockMvc.perform(authed(post(BASE + "/" + id + "/complete"))).andExpect(status().isOk());
        mockMvc.perform(authed(post(BASE + "/" + id + "/complete"))).andExpect(status().isConflict());

        // Hoan thanh roi cat di: giu completed_at, khoi phuc ve COMPLETED.
        mockMvc.perform(authed(post(BASE + "/" + id + "/archive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.completedAt").exists());
        mockMvc.perform(authed(post(BASE + "/" + id + "/restore")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(authed(post(BASE + "/" + id + "/reopen")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
    }

    // ---- Tien do (R9) ----

    @Test
    void progressIsTheAverageOfTheLeaves() throws Exception {
        long projectId = createProject(null, NAME);
        tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.IN_PROGRESS, 40));
        tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.DONE, 100));

        mockMvc.perform(authed(get(BASE + "/" + projectId)))
                .andExpect(jsonPath("$.progress").value(70));
        mockMvc.perform(authed(get(BASE)))
                .andExpect(jsonPath("$[?(@.id == %s)].progress", projectId).value(70));
    }

    @Test
    void onlyLeavesCountWhenATaskHasSubtasks() throws Exception {
        long projectId = createProject(null, NAME);
        Task parent = tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.IN_PROGRESS, 80));
        tasks.saveAndFlush(TaskTestData.task(projectId, parent.getId(), TaskStatus.DONE, 100));
        tasks.saveAndFlush(TaskTestData.task(projectId, parent.getId(), TaskStatus.TODO, 0));

        mockMvc.perform(authed(get(BASE + "/" + projectId)))
                .andExpect(jsonPath("$.progress").value(50));
    }

    @Test
    void projectWithoutEligibleTasksHasNoProgress() throws Exception {
        long emptyId = createProject(null, NAME);
        long cancelledId = createProject(null, NAME + "-huy");
        tasks.saveAndFlush(TaskTestData.task(cancelledId, null, TaskStatus.CANCELLED, 30));

        mockMvc.perform(authed(get(BASE + "/" + emptyId)))
                .andExpect(jsonPath("$.progress").doesNotExist());
        mockMvc.perform(authed(get(BASE + "/" + cancelledId)))
                .andExpect(jsonPath("$.progress").doesNotExist());
    }

    // ---- Xoa (A3) ----

    @Test
    void deletingAProjectSendsItsTasksToTheInbox() throws Exception {
        long projectId = createProject(null, NAME);
        Task task = tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.TODO, 0));

        mockMvc.perform(authed(delete(BASE + "/" + projectId))).andExpect(status().isNoContent());

        // DB dat task.project_id ve NULL (Inbox); lam moi bo nho dem de doc lai tu DB.
        entityManager.flush();
        entityManager.clear();
        Task reloaded = tasks.findById(task.getId()).orElseThrow();
        assertThat(reloaded.getProjectId()).isNull();
    }

    // ---- Bao mat ----

    @Test
    void requestsWithoutTokenAreUnauthorized() throws Exception {
        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(projectJson(null, NAME)))
                .andExpect(status().isUnauthorized());
    }

    // ---- Ham phu ----

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, authorization);
    }

    private long createProject(Long goalId, String name) throws Exception {
        String body = mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(goalId, name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    /** Goal tao thang qua repository de dat dung trang thai can thu (CHECK V3 yeu cau COMPLETED co completed_at). */
    private long saveGoal(WorkStatus status) {
        Goal goal = new Goal();
        goal.setName("zz-test-goal");
        goal.setStatus(status);
        if (status == WorkStatus.COMPLETED) {
            goal.setCompletedAt(Instant.now());
        }
        return goals.saveAndFlush(goal).getId();
    }

    private void closeGoal(long goalId) {
        Goal goal = goals.findById(goalId).orElseThrow();
        goal.setStatus(WorkStatus.ARCHIVED);
        goals.saveAndFlush(goal);
    }

    private void reopenGoal(long goalId) {
        Goal goal = goals.findById(goalId).orElseThrow();
        goal.setStatus(WorkStatus.ACTIVE);
        goal.setCompletedAt(null);
        goals.saveAndFlush(goal);
    }

    /** Ten trong test toan ky tu ASCII, khong can escape. */
    private static String projectJson(Long goalId, String name) {
        return "{\"goalId\":" + goalId + ",\"name\":\"" + name + "\"}";
    }
}
