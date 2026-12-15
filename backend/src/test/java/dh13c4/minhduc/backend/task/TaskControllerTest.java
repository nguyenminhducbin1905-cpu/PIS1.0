package dh13c4.minhduc.backend.task;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.tag.Tag;
import dh13c4.minhduc.backend.tag.TagRepository;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

/** Chay tren PostgreSQL dev trong transaction cua test, tu rollback sau moi ca (ten zz-test-*). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskControllerTest {

    private static final String BASE = "/api/tasks";
    private static final String TITLE = "zz-test-task";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private GoalRepository goals;

    @Autowired
    private TagRepository tags;

    @Autowired
    private TaskRescheduleHistoryRepository rescheduleHistory;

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
        long projectId = saveProject(WorkStatus.ACTIVE);
        long tagId = saveTag("zz-test-task-tag");

        String created = doPost(BASE, "{\"projectId\":" + projectId + ",\"title\":\"" + TITLE
                        + "\",\"tagIds\":[" + tagId + "]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.title").value(TITLE))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.progress").value(0))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.tagIds[0]").value(tagId))
                .andExpect(jsonPath("$.hasEligibleSubtasks").value(false))
                .andExpect(jsonPath("$.dueAt").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = idOf(created);

        doGet(BASE + "/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        doGet(BASE + "?projectId=" + projectId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));

        doPut(BASE + "/" + id, "{\"projectId\":" + projectId + ",\"title\":\"" + TITLE + "-2\","
                        + "\"priority\":\"HIGH\",\"estimatedMinutes\":30,\"actualMinutes\":10,\"tagIds\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(TITLE + "-2"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.estimatedMinutes").value(30))
                .andExpect(jsonPath("$.actualMinutes").value(10))
                .andExpect(jsonPath("$.tagIds.length()").value(0));

        doDelete(BASE + "/" + id).andExpect(status().isNoContent());
        doGet(BASE + "/" + id).andExpect(status().isNotFound());
    }

    @Test
    void dueAtCanOnlyBeSetWhenCreating() throws Exception {
        String created = doPost(BASE, "{\"title\":\"" + TITLE + "\",\"dueAt\":\"2026-12-31T10:00:00Z\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dueAt").value("2026-12-31T10:00:00Z"))
                .andReturn().getResponse().getContentAsString();
        long id = idOf(created);

        // PUT khong co truong dueAt: gui kem cung bi bo qua, han khong doi (luat R10).
        doPut(BASE + "/" + id, "{\"title\":\"" + TITLE + "-2\",\"priority\":\"MEDIUM\","
                        + "\"dueAt\":\"2027-01-01T00:00:00Z\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueAt").value("2026-12-31T10:00:00Z"));
    }

    @Test
    void invalidInputIsBadRequest() throws Exception {
        doPost(BASE, "{\"title\":\"\"}").andExpect(status().isBadRequest());
        doPost(BASE, "{\"title\":\"" + "a".repeat(256) + "\"}").andExpect(status().isBadRequest());
        doPost(BASE, "{\"title\":\"" + TITLE + "\",\"estimatedMinutes\":-1}").andExpect(status().isBadRequest());
        doPost(BASE, "{\"title\":\"" + TITLE + "\",\"tagIds\":[" + UNKNOWN_ID + "]}")
                .andExpect(status().isBadRequest());
        doPost(BASE, "{\"title\":\"" + TITLE + "\",\"projectId\":" + UNKNOWN_ID + "}")
                .andExpect(status().isBadRequest());
        doPost(BASE, "{\"title\":\"" + TITLE + "\",\"parentTaskId\":" + UNKNOWN_ID + "}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownIdIsNotFound() throws Exception {
        doGet(BASE + "/" + UNKNOWN_ID).andExpect(status().isNotFound());
        doPut(BASE + "/" + UNKNOWN_ID, updateJson(null, null, TITLE)).andExpect(status().isNotFound());
        doDelete(BASE + "/" + UNKNOWN_ID).andExpect(status().isNotFound());
        doPut(BASE + "/" + UNKNOWN_ID + "/progress", "{\"progress\":10}").andExpect(status().isNotFound());
        doPut(BASE + "/" + UNKNOWN_ID + "/status", "{\"status\":\"DONE\"}").andExpect(status().isNotFound());
        doPost(BASE + "/" + UNKNOWN_ID + "/reopen", null).andExpect(status().isNotFound());
    }

    @Test
    void listIsSortedByPriorityAndCanBeFiltered() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long low = createTask(projectId, null, TITLE + "-thap", "LOW");
        long high = createTask(projectId, null, TITLE + "-cao", "HIGH");
        long inbox = createTask(null, null, TITLE + "-inbox", null);
        setStatus(high, "DONE").andExpect(status().isOk());

        // Uu tien cao (1) truoc, thap (3) sau.
        doGet(BASE + "?projectId=" + projectId)
                .andExpect(jsonPath("$[0].id").value(high))
                .andExpect(jsonPath("$[1].id").value(low));
        doGet(BASE + "?inbox=true")
                .andExpect(jsonPath("$[?(@.id == %s)]", inbox).isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == %s)]", low).isEmpty());
        doGet(BASE + "?projectId=" + projectId + "&status=DONE")
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(high));
    }

    // ---- Task la (R3) ----

    @Test
    void leafProgressAndStatusFollowTheRules() throws Exception {
        long id = createTask(null, null, TITLE, null);

        setProgress(id, 40).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.progress").value(40));

        String done = setProgress(id, 100).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.completedAt").exists())
                .andReturn().getResponse().getContentAsString();
        String completedAt = JsonPath.read(done, "$.completedAt");

        // Dat DONE khi da DONE khong ghi de completed_at.
        setStatus(id, "DONE").andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAt").value(completedAt));
        setProgress(id, 100).andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAt").value(completedAt));

        // DONE dat IN_PROGRESS ve 0, xoa completed_at.
        setStatus(id, "IN_PROGRESS").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.progress").value(0))
                .andExpect(jsonPath("$.completedAt").doesNotExist());

        // DONE roi progress 0 ve TODO.
        setStatus(id, "DONE").andExpect(status().isOk());
        setProgress(id, 0).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
    }

    @Test
    void invalidProgressOrStatusIsBadRequest() throws Exception {
        long id = createTask(null, null, TITLE, null);

        setProgress(id, 101).andExpect(status().isBadRequest());
        setProgress(id, -1).andExpect(status().isBadRequest());
        // CANCELLED di qua thao tac Huy rieng, khong dat truc tiep duoc.
        setStatus(id, "CANCELLED").andExpect(status().isBadRequest());
    }

    @Test
    void cancelledTaskRejectsStateChangesExceptReopen() throws Exception {
        long id = saveTask(TaskTestData.task(null, null, TaskStatus.CANCELLED, 10));

        setProgress(id, 50).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TASK_CANCELLED"));
        setStatus(id, "TODO").andExpect(status().isConflict());

        doPost(BASE + "/" + id + "/reopen", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.progress").value(0))
                .andExpect(jsonPath("$.cancelledAt").doesNotExist());
    }

    @Test
    void reopenAnOpenTaskIsConflict() throws Exception {
        long id = createTask(null, null, TITLE, null);

        doPost(BASE + "/" + id + "/reopen", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_REOPENABLE"));
    }

    // ---- Task cha (R4, R5) ----

    @Test
    void parentIsDerivedFromItsSubtasks() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        long first = createTask(null, parent, TITLE + "-1", null);
        long second = createTask(null, parent, TITLE + "-2", null);

        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.hasEligibleSubtasks").value(true))
                .andExpect(jsonPath("$.status").value("TODO"));

        setProgress(first, 100).andExpect(status().isOk());
        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.progress").value(50))
                .andExpect(jsonPath("$.completedAt").doesNotExist());

        setProgress(second, 100).andExpect(status().isOk());
        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.progress").value(100))
                .andExpect(jsonPath("$.completedAt").exists());

        // Mo lai mot subtask thi cha tu mo lai.
        doPost(BASE + "/" + first + "/reopen", null).andExpect(status().isOk());
        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.progress").value(50))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
    }

    @Test
    void parentStateCannotBeSetByHandWhileItHasEligibleSubtasks() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        createTask(null, parent, TITLE + "-1", null);

        setProgress(parent, 50).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_DERIVED"));
        setStatus(parent, "DONE").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_DERIVED"));
        doPost(BASE + "/" + parent + "/reopen", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_DERIVED"));
    }

    @Test
    void addingTheFirstSubtaskMakesAnExistingDoneTaskDerived() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        setStatus(parent, "DONE").andExpect(status().isOk());

        createTask(null, parent, TITLE + "-1", null);

        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.progress").value(0))
                .andExpect(jsonPath("$.completedAt").doesNotExist());
    }

    // ---- Subtask (R2) ----

    @Test
    void subtaskDepthIsLimitedToOneLevel() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        long child = createTask(null, parent, TITLE + "-1", null);
        long other = createTask(null, null, TITLE + "-khac", null);

        // Subtask khong co subtask.
        doPost(BASE, createJson(null, child, TITLE + "-chau", null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SUBTASK_DEPTH"));
        // Task da co con khong thanh subtask duoc.
        doPut(BASE + "/" + parent, updateJson(null, other, TITLE)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HAS_SUBTASKS"));
        // Task khong la cha cua chinh no.
        doPut(BASE + "/" + other, updateJson(null, other, TITLE)).andExpect(status().isBadRequest());
    }

    @Test
    void subtaskAlwaysFollowsTheProjectOfItsParent() throws Exception {
        long firstProject = saveProject(WorkStatus.ACTIVE);
        long secondProject = saveProject(WorkStatus.ACTIVE);
        long parent = createTask(firstProject, null, TITLE, null);

        // projectId trong request cua subtask bi bo qua.
        doPost(BASE, createJson(secondProject, parent, TITLE + "-1", null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(firstProject));
    }

    @Test
    void movingAParentMovesItsSubtasksToo() throws Exception {
        long firstProject = saveProject(WorkStatus.ACTIVE);
        long secondProject = saveProject(WorkStatus.ACTIVE);
        long parent = createTask(firstProject, null, TITLE, null);
        long child = createTask(null, parent, TITLE + "-1", null);

        doPut(BASE + "/" + parent, updateJson(secondProject, null, TITLE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(secondProject));

        doGet(BASE + "/" + child).andExpect(jsonPath("$.projectId").value(secondProject));
    }

    @Test
    void anInboxTaskCanBeMovedIntoAProject() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long id = createTask(null, null, TITLE, null);

        doPut(BASE + "/" + id, updateJson(projectId, null, TITLE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(projectId));
        doGet(BASE + "?inbox=true").andExpect(jsonPath("$[?(@.id == %s)]", id).isEmpty());
    }

    @Test
    void detachingASubtaskRecomputesTheOldParent() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long parent = createTask(projectId, null, TITLE, null);
        long done = createTask(null, parent, TITLE + "-xong", null);
        long todo = createTask(null, parent, TITLE + "-chua", null);
        setProgress(done, 100).andExpect(status().isOk());
        doGet(BASE + "/" + parent).andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Go subtask chua lam ra khoi cha: cha chi con subtask da xong nen thanh DONE.
        doPut(BASE + "/" + todo, updateJson(projectId, null, TITLE + "-chua")).andExpect(status().isOk())
                .andExpect(jsonPath("$.parentTaskId").doesNotExist());

        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.progress").value(100));
    }

    @Test
    void deletingSubtasksRecomputesTheParent() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        long done = createTask(null, parent, TITLE + "-xong", null);
        long todo = createTask(null, parent, TITLE + "-chua", null);
        setProgress(done, 100).andExpect(status().isOk());

        // Xoa subtask chua xong: cha chi con subtask DONE nen thanh DONE.
        doDelete(BASE + "/" + todo).andExpect(status().isNoContent());
        doGet(BASE + "/" + parent).andExpect(jsonPath("$.status").value("DONE"));

        // Xoa not subtask cuoi: cha khong con con du dieu kien, thanh la va giu trang thai da luu (R5).
        doDelete(BASE + "/" + done).andExpect(status().isNoContent());
        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.hasEligibleSubtasks").value(false))
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void parentWithAllSubtasksCancelledBecomesALeafAgain() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long parent = saveTask(TaskTestData.task(projectId, null, TaskStatus.IN_PROGRESS, 60));
        saveTask(TaskTestData.task(projectId, parent, TaskStatus.CANCELLED, 10));

        doGet(BASE + "/" + parent).andExpect(jsonPath("$.hasEligibleSubtasks").value(false));
        // La nen dat tay duoc.
        setProgress(parent, 70).andExpect(status().isOk()).andExpect(jsonPath("$.progress").value(70));
    }

    @Test
    void reopeningACancelledParentRecomputesFromItsDoneSubtasks() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long parent = saveTask(TaskTestData.task(projectId, null, TaskStatus.CANCELLED, 0));
        saveTask(TaskTestData.task(projectId, parent, TaskStatus.DONE, 100));
        saveTask(TaskTestData.task(projectId, parent, TaskStatus.CANCELLED, 0));

        // Cac con con lai deu DONE nen cha mo lai thanh DONE (ca da biet, luat R4).
        doPost(BASE + "/" + parent + "/reopen", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.progress").value(100))
                .andExpect(jsonPath("$.completedAt").exists())
                .andExpect(jsonPath("$.cancelledAt").doesNotExist());
    }

    // ---- Khoi da dong (R7) ----

    @Test
    void anOpenTaskCannotBeAddedToAClosedBlock() throws Exception {
        long completedProject = saveProject(WorkStatus.COMPLETED);
        long archivedProject = saveProject(WorkStatus.ARCHIVED);
        long goalId = saveGoal(WorkStatus.ARCHIVED);
        long projectInClosedGoal = saveProjectInGoal(goalId);
        long cancelledParent = saveTask(TaskTestData.task(null, null, TaskStatus.CANCELLED, 0));

        doPost(BASE, createJson(completedProject, null, TITLE, null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROJECT_CLOSED"));
        doPost(BASE, createJson(archivedProject, null, TITLE, null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROJECT_CLOSED"));
        doPost(BASE, createJson(projectInClosedGoal, null, TITLE, null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GOAL_CLOSED"));
        doPost(BASE, createJson(null, cancelledParent, TITLE, null)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_CANCELLED"));
    }

    @Test
    void aDoneTaskCannotBeReopenedInAClosedProject() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long id = createTask(projectId, null, TITLE, null);
        setStatus(id, "DONE").andExpect(status().isOk());
        archiveProject(projectId);

        doPost(BASE + "/" + id + "/reopen", null).andExpect(status().isConflict());
        setProgress(id, 50).andExpect(status().isConflict());
        setStatus(id, "TODO").andExpect(status().isConflict());
        // Van sua duoc noi dung va giu nguyen trang thai DONE.
        doPut(BASE + "/" + id, updateJson(projectId, null, TITLE + "-moi")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void anOpenTaskCannotBeMovedIntoAClosedProjectButADoneOneCan() throws Exception {
        long closedProject = saveProject(WorkStatus.ARCHIVED);
        long openTask = createTask(null, null, TITLE, null);
        long doneTask = createTask(null, null, TITLE + "-xong", null);
        setStatus(doneTask, "DONE").andExpect(status().isOk());

        doPut(BASE + "/" + openTask, updateJson(closedProject, null, TITLE)).andExpect(status().isConflict());
        doPut(BASE + "/" + doneTask, updateJson(closedProject, null, TITLE + "-xong")).andExpect(status().isOk());
    }

    @Test
    void aSubtaskOfACancelledParentCannotBeReopenedOrAttached() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long parent = saveTask(TaskTestData.task(projectId, null, TaskStatus.CANCELLED, 0));
        long doneChild = saveTask(TaskTestData.task(projectId, parent, TaskStatus.DONE, 100));
        long openTask = createTask(projectId, null, TITLE, null);

        doPost(BASE + "/" + doneChild + "/reopen", null).andExpect(status().isConflict());
        doPut(BASE + "/" + openTask, updateJson(projectId, parent, TITLE)).andExpect(status().isConflict());
    }

    // ---- Huy (R3, R6) ----

    @Test
    void cancelingALeafKeepsItsProgress() throws Exception {
        long id = createTask(null, null, TITLE, null);
        setProgress(id, 30).andExpect(status().isOk());

        doPost(BASE + "/" + id + "/cancel", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.progress").value(30))
                .andExpect(jsonPath("$.cancelledAt").exists())
                .andExpect(jsonPath("$.completedAt").doesNotExist());
        // Da huy roi khong huy lai duoc.
        doPost(BASE + "/" + id + "/cancel", null).andExpect(status().isConflict());
    }

    @Test
    void aDoneTaskCannotBeCancelledUntilItIsReopened() throws Exception {
        long id = createTask(null, null, TITLE, null);
        setStatus(id, "DONE").andExpect(status().isOk());

        doPost(BASE + "/" + id + "/cancel", null).andExpect(status().isConflict());

        doPost(BASE + "/" + id + "/reopen", null).andExpect(status().isOk());
        doPost(BASE + "/" + id + "/cancel", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelingAParentCancelsOnlyItsOpenSubtasksWithOneSharedTimestamp() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long parent = createTask(projectId, null, TITLE, null);
        long done = createTask(null, parent, TITLE + "-xong", null);
        long todo = createTask(null, parent, TITLE + "-chua", null);
        long working = createTask(null, parent, TITLE + "-dang", null);
        setProgress(done, 100).andExpect(status().isOk());
        setProgress(working, 20).andExpect(status().isOk());

        String body = doPost(BASE + "/" + parent + "/cancel", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").exists())
                .andReturn().getResponse().getContentAsString();
        String cancelledAt = JsonPath.read(body, "$.cancelledAt");

        // Cac con dang mo bi huy cung mot moc, giu progress.
        doGet(BASE + "/" + todo)
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").value(cancelledAt));
        doGet(BASE + "/" + working)
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.progress").value(20))
                .andExpect(jsonPath("$.cancelledAt").value(cancelledAt));
        // Con DONE giu nguyen.
        doGet(BASE + "/" + done)
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.completedAt").exists())
                .andExpect(jsonPath("$.cancelledAt").doesNotExist());
    }

    @Test
    void cancelingASubtaskRecomputesTheParent() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        long done = createTask(null, parent, TITLE + "-xong", null);
        long todo = createTask(null, parent, TITLE + "-chua", null);
        setProgress(done, 100).andExpect(status().isOk());
        doGet(BASE + "/" + parent).andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Huy con chua lam: cha chi con con DONE nen thanh DONE.
        doPost(BASE + "/" + todo + "/cancel", null).andExpect(status().isOk());

        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.progress").value(100));
    }

    @Test
    void cancelingTheLastSubtaskTurnsTheParentBackIntoALeaf() throws Exception {
        long parent = createTask(null, null, TITLE, null);
        long only = createTask(null, parent, TITLE + "-1", null);

        doPost(BASE + "/" + only + "/cancel", null).andExpect(status().isOk());

        // Khong con con du dieu kien: cha thanh la (R5), giu trang thai da luu va dat tay duoc.
        doGet(BASE + "/" + parent)
                .andExpect(jsonPath("$.hasEligibleSubtasks").value(false))
                .andExpect(jsonPath("$.status").value("TODO"));
        setProgress(parent, 50).andExpect(status().isOk()).andExpect(jsonPath("$.progress").value(50));
    }

    @Test
    void cancelingIsAllowedInsideAClosedProject() throws Exception {
        long projectId = saveProject(WorkStatus.ACTIVE);
        long id = createTask(projectId, null, TITLE, null);
        archiveProject(projectId);

        // Huy la dong viec, khong phai mo them viec vao khoi da dong.
        doPost(BASE + "/" + id + "/cancel", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    // ---- Doi han (R10) ----

    @Test
    void creatingWritesNoHistoryButEveryLaterChangeWritesOneRow() throws Exception {
        long id = createTaskDueAt("2026-12-31T10:00:00Z");
        doGet(BASE + "/" + id + "/reschedules").andExpect(jsonPath("$.length()").value(0));

        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":\"2027-01-05T10:00:00Z\",\"reason\":\"ban hop\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueAt").value("2027-01-05T10:00:00Z"));
        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":\"2027-01-10T10:00:00Z\"}")
                .andExpect(status().isOk());

        // Moi nhat truoc: hai lan doi thi co hai dong.
        doGet(BASE + "/" + id + "/reschedules")
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].oldDueAt").value("2027-01-05T10:00:00Z"))
                .andExpect(jsonPath("$[0].newDueAt").value("2027-01-10T10:00:00Z"))
                .andExpect(jsonPath("$[0].reason").doesNotExist())
                .andExpect(jsonPath("$[0].source").value("USER"))
                .andExpect(jsonPath("$[1].oldDueAt").value("2026-12-31T10:00:00Z"))
                .andExpect(jsonPath("$[1].newDueAt").value("2027-01-05T10:00:00Z"))
                .andExpect(jsonPath("$[1].reason").value("ban hop"));
    }

    @Test
    void settingTheFirstDueDateAndClearingItAreBothRecorded() throws Exception {
        long id = createTask(null, null, TITLE, null);

        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":\"2027-01-05T10:00:00Z\"}")
                .andExpect(status().isOk());
        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":null}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueAt").doesNotExist());

        doGet(BASE + "/" + id + "/reschedules")
                .andExpect(jsonPath("$.length()").value(2))
                // Bo han: co moc cu, khong co moc moi.
                .andExpect(jsonPath("$[0].oldDueAt").value("2027-01-05T10:00:00Z"))
                .andExpect(jsonPath("$[0].newDueAt").doesNotExist())
                // Dat han lan dau: khong co moc cu.
                .andExpect(jsonPath("$[1].oldDueAt").doesNotExist())
                .andExpect(jsonPath("$[1].newDueAt").value("2027-01-05T10:00:00Z"));
    }

    @Test
    void theSameDueDateWritesNoHistory() throws Exception {
        long id = createTaskDueAt("2026-12-31T10:00:00Z");

        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":\"2026-12-31T10:00:00Z\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueAt").value("2026-12-31T10:00:00Z"));

        doGet(BASE + "/" + id + "/reschedules").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rescheduleReasonIsLimitedTo255Characters() throws Exception {
        long id = createTask(null, null, TITLE, null);

        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":\"2027-01-05T10:00:00Z\",\"reason\":\""
                        + "a".repeat(256) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletingATaskRemovesItsRescheduleHistory() throws Exception {
        long id = createTaskDueAt("2026-12-31T10:00:00Z");
        doPut(BASE + "/" + id + "/due-at", "{\"dueAt\":\"2027-01-05T10:00:00Z\"}").andExpect(status().isOk());
        assertThat(rescheduleHistory.countByTaskId(id)).isEqualTo(1);

        doDelete(BASE + "/" + id).andExpect(status().isNoContent());

        // DB xoa theo task (ON DELETE CASCADE); lam moi bo nho dem de doc lai tu DB.
        entityManager.flush();
        entityManager.clear();
        assertThat(rescheduleHistory.countByTaskId(id)).isZero();
    }

    @Test
    void cancelAndRescheduleOnAnUnknownTaskAreNotFound() throws Exception {
        doPost(BASE + "/" + UNKNOWN_ID + "/cancel", null).andExpect(status().isNotFound());
        doPut(BASE + "/" + UNKNOWN_ID + "/due-at", "{\"dueAt\":null}").andExpect(status().isNotFound());
        doGet(BASE + "/" + UNKNOWN_ID + "/reschedules").andExpect(status().isNotFound());
    }

    // ---- Bao mat ----

    @Test
    void requestsWithoutTokenAreUnauthorized() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get(BASE)).andExpect(status().isUnauthorized());
        mockMvc.perform(MockMvcRequestBuilders.post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content(createJson(null, null, TITLE, null)))
                .andExpect(status().isUnauthorized());
    }

    // ---- Ham phu ----

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, authorization);
    }

    private ResultActions doGet(String path) throws Exception {
        return mockMvc.perform(authed(MockMvcRequestBuilders.get(path)));
    }

    private ResultActions doDelete(String path) throws Exception {
        return mockMvc.perform(authed(MockMvcRequestBuilders.delete(path)));
    }

    private ResultActions doPost(String path, String json) throws Exception {
        MockHttpServletRequestBuilder request = authed(MockMvcRequestBuilders.post(path));
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    private ResultActions doPut(String path, String json) throws Exception {
        return mockMvc.perform(authed(MockMvcRequestBuilders.put(path))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions setProgress(long id, int progress) throws Exception {
        return doPut(BASE + "/" + id + "/progress", "{\"progress\":" + progress + "}");
    }

    private ResultActions setStatus(long id, String status) throws Exception {
        return doPut(BASE + "/" + id + "/status", "{\"status\":\"" + status + "\"}");
    }

    private long createTask(Long projectId, Long parentId, String title, String priority) throws Exception {
        String body = doPost(BASE, createJson(projectId, parentId, title, priority))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return idOf(body);
    }

    /** Tao task co han ngay luc tao (khong ghi lich su doi han). */
    private long createTaskDueAt(String dueAt) throws Exception {
        String body = doPost(BASE, "{\"title\":\"" + TITLE + "\",\"dueAt\":\"" + dueAt + "\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return idOf(body);
    }

    private static long idOf(String body) {
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    /** Task tao thang qua repository de dat dung trang thai can thu (vi du CANCELLED chua co API Huy). */
    private long saveTask(Task task) {
        return tasks.saveAndFlush(task).getId();
    }

    private long saveProject(WorkStatus status) {
        Project project = new Project();
        project.setName("zz-test-project");
        project.setStatus(status);
        if (status == WorkStatus.COMPLETED) {
            project.setCompletedAt(Instant.now());
        }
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

    private long saveProjectInGoal(long goalId) {
        Project project = new Project();
        project.setName("zz-test-project");
        project.setGoalId(goalId);
        return projects.saveAndFlush(project).getId();
    }

    private void archiveProject(long projectId) {
        Project project = projects.findById(projectId).orElseThrow();
        project.setStatus(WorkStatus.ARCHIVED);
        projects.saveAndFlush(project);
    }

    private long saveTag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tags.saveAndFlush(tag).getId();
    }

    /** Ten trong test toan ky tu ASCII, khong can escape. */
    private static String createJson(Long projectId, Long parentId, String title, String priority) {
        return "{\"projectId\":" + projectId + ",\"parentTaskId\":" + parentId + ",\"title\":\"" + title
                + "\",\"priority\":" + (priority == null ? "null" : "\"" + priority + "\"") + "}";
    }

    private static String updateJson(Long projectId, Long parentId, String title) {
        return "{\"projectId\":" + projectId + ",\"parentTaskId\":" + parentId + ",\"title\":\"" + title
                + "\",\"priority\":\"MEDIUM\"}";
    }
}
