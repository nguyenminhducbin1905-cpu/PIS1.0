package dh13c4.minhduc.backend.goal;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import jakarta.persistence.EntityManager;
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
class GoalControllerTest {

    private static final String BASE = "/api/goals";
    private static final String NAME = "zz-test-goal";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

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
        long id = createGoal(NAME);

        mockMvc.perform(authed(get(BASE + "/" + id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value(NAME))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.completedAt").doesNotExist())
                .andExpect(jsonPath("$.progress").doesNotExist())
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists());

        mockMvc.perform(authed(get(BASE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '%s')]", NAME).isNotEmpty());

        mockMvc.perform(authed(put(BASE + "/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content(goalJson(NAME + "-2", "2026-01-01", "2026-06-30")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(NAME + "-2"))
                .andExpect(jsonPath("$.startDate").value("2026-01-01"))
                .andExpect(jsonPath("$.dueDate").value("2026-06-30"));

        mockMvc.perform(authed(delete(BASE + "/" + id)))
                .andExpect(status().isNoContent());
        mockMvc.perform(authed(get(BASE + "/" + id)))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidInputIsBadRequest() throws Exception {
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(goalJson("", null, null)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(goalJson("a".repeat(151), null, null)))
                .andExpect(status().isBadRequest());
        // Ngay ket thuc truoc ngay bat dau.
        mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(goalJson(NAME, "2026-06-30", "2026-01-01")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdIsNotFound() throws Exception {
        mockMvc.perform(authed(get(BASE + "/" + UNKNOWN_ID))).andExpect(status().isNotFound());
        mockMvc.perform(authed(put(BASE + "/" + UNKNOWN_ID)).contentType(MediaType.APPLICATION_JSON)
                        .content(goalJson(NAME, null, null)))
                .andExpect(status().isNotFound());
        mockMvc.perform(authed(delete(BASE + "/" + UNKNOWN_ID))).andExpect(status().isNotFound());
        mockMvc.perform(authed(post(BASE + "/" + UNKNOWN_ID + "/complete"))).andExpect(status().isNotFound());
    }

    // ---- Trang thai (R8) ----

    @Test
    void completeArchiveRestoreReopenFlow() throws Exception {
        long id = createGoal(NAME);

        mockMvc.perform(authed(post(BASE + "/" + id + "/complete")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").exists());

        // Hoan thanh roi khong hoan thanh lai duoc.
        mockMvc.perform(authed(post(BASE + "/" + id + "/complete")))
                .andExpect(status().isConflict());

        // Hoan thanh roi cat di: giu completed_at.
        mockMvc.perform(authed(post(BASE + "/" + id + "/archive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.completedAt").exists());

        // Khoi phuc ve COMPLETED vi da co completed_at.
        mockMvc.perform(authed(post(BASE + "/" + id + "/restore")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.completedAt").exists());

        mockMvc.perform(authed(post(BASE + "/" + id + "/reopen")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
    }

    @Test
    void archiveFromActiveThenRestoreGoesBackToActive() throws Exception {
        long id = createGoal(NAME);

        mockMvc.perform(authed(post(BASE + "/" + id + "/archive")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.completedAt").doesNotExist());

        mockMvc.perform(authed(post(BASE + "/" + id + "/restore")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void restoreAndReopenOnTheWrongStateAreConflicts() throws Exception {
        long id = createGoal(NAME);

        mockMvc.perform(authed(post(BASE + "/" + id + "/restore"))).andExpect(status().isConflict());
        mockMvc.perform(authed(post(BASE + "/" + id + "/reopen"))).andExpect(status().isConflict());
    }

    @Test
    void completeIsBlockedWhileAProjectIsActive() throws Exception {
        long goalId = createGoal(NAME);
        long projectId = createProjectIn(goalId);

        mockMvc.perform(authed(post(BASE + "/" + goalId + "/complete")))
                .andExpect(status().isConflict());

        // Project ARCHIVED khong chan Goal hoan thanh.
        mockMvc.perform(authed(post("/api/projects/" + projectId + "/archive"))).andExpect(status().isOk());
        mockMvc.perform(authed(post(BASE + "/" + goalId + "/complete")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    // ---- Tien do (R9) ----

    @Test
    void progressAveragesLeavesOfAllProjectsAndArchivedProjectsStillCount() throws Exception {
        long goalId = createGoal(NAME);
        long doneProject = createProjectIn(goalId);
        long todoProject = createProjectIn(goalId);
        tasks.saveAndFlush(TaskTestData.task(doneProject, null, TaskStatus.DONE, 100));
        tasks.saveAndFlush(TaskTestData.task(todoProject, null, TaskStatus.TODO, 0));

        mockMvc.perform(authed(get(BASE + "/" + goalId)))
                .andExpect(jsonPath("$.progress").value(50));

        // Cat Project da xong di thi tien do Goal khong tut.
        mockMvc.perform(authed(post("/api/projects/" + doneProject + "/archive"))).andExpect(status().isOk());
        mockMvc.perform(authed(get(BASE + "/" + goalId)))
                .andExpect(jsonPath("$.progress").value(50));
        mockMvc.perform(authed(get(BASE)))
                .andExpect(jsonPath("$[?(@.id == %s)].progress", goalId).value(50));
    }

    @Test
    void goalWithoutAnyEligibleTaskHasNoProgress() throws Exception {
        long goalId = createGoal(NAME);
        long projectId = createProjectIn(goalId);
        tasks.saveAndFlush(TaskTestData.task(projectId, null, TaskStatus.CANCELLED, 40));

        mockMvc.perform(authed(get(BASE + "/" + goalId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress").doesNotExist());
    }

    // ---- Xoa (A3) ----

    @Test
    void deletingAGoalKeepsItsProjects() throws Exception {
        long goalId = createGoal(NAME);
        long projectId = createProjectIn(goalId);

        mockMvc.perform(authed(delete(BASE + "/" + goalId))).andExpect(status().isNoContent());

        // DB dat project.goal_id ve NULL; lam moi bo nho dem cua Hibernate de doc lai tu DB.
        entityManager.flush();
        entityManager.clear();
        Project project = projects.findById(projectId).orElseThrow();
        assertThat(project.getGoalId()).isNull();
    }

    // ---- Bao mat ----

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(BASE + "/1/complete")).andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithInvalidTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get(BASE).header(HttpHeaders.AUTHORIZATION, "Bearer khong.phai.jwt"))
                .andExpect(status().isUnauthorized());
    }

    // ---- Ham phu ----

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, authorization);
    }

    private long createGoal(String name) throws Exception {
        String body = mockMvc.perform(authed(post(BASE)).contentType(MediaType.APPLICATION_JSON)
                        .content(goalJson(name, null, null)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    private long createProjectIn(long goalId) {
        Project project = new Project();
        project.setGoalId(goalId);
        project.setName("zz-test-project");
        return projects.saveAndFlush(project).getId();
    }

    /** Ten va ngay trong test toan ky tu ASCII, khong can escape. */
    private static String goalJson(String name, String startDate, String dueDate) {
        return "{\"name\":\"" + name + "\""
                + ",\"startDate\":" + quoted(startDate)
                + ",\"dueDate\":" + quoted(dueDate) + "}";
    }

    private static String quoted(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
