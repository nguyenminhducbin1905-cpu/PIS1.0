package dh13c4.minhduc.backend.task;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.ApiCalls;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Chan lan nhau giua cac task (lat C). Chay trong transaction cua test, tu rollback (ten zz-test-*). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskBlockingControllerTest {

    private static final String BASE = "/api/tasks";
    private static final long UNKNOWN_ID = 999_999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private EntityManager entityManager;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;

    @BeforeEach
    void login() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
    }

    // ---- Co "dang bi chan" ----

    @Test
    void theBlockedFlagFollowsTheStateOfTheBlocker() throws Exception {
        long blocker = createTask(null, null, null, "zz-test-chan");

        long blocked = createTask(null, null, blocker, "zz-test-bi-chan");
        api.get(BASE + "/" + blocked)
                .andExpect(jsonPath("$.blockedByTaskId").value(blocker))
                .andExpect(jsonPath("$.blockedByTitle").value("zz-test-chan"))
                .andExpect(jsonPath("$.blocked").value(true));

        // Task chan xong thi het bi chan nhung van giu tham chieu.
        api.put(BASE + "/" + blocker + "/status", "{\"status\":\"DONE\"}").andExpect(status().isOk());
        api.get(BASE + "/" + blocked)
                .andExpect(jsonPath("$.blockedByTaskId").value(blocker))
                .andExpect(jsonPath("$.blocked").value(false));

        // Mo lai thi lai bi chan; huy cung mo chan.
        api.post(BASE + "/" + blocker + "/reopen", null).andExpect(status().isOk());
        api.get(BASE + "/" + blocked).andExpect(jsonPath("$.blocked").value(true));
        api.post(BASE + "/" + blocker + "/cancel", null).andExpect(status().isOk());
        api.get(BASE + "/" + blocked).andExpect(jsonPath("$.blocked").value(false));
    }

    @Test
    void aClosedTaskIsNeverFlaggedAsBlocked() throws Exception {
        long blocker = createTask(null, null, null, "zz-test-chan");
        long blocked = createTask(null, null, blocker, "zz-test-bi-chan");

        // Co co hieu luc chi khi chinh task dang mo; task bi chan van dat duoc trang thai (khong ep buoc).
        api.put(BASE + "/" + blocked + "/status", "{\"status\":\"DONE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.blockedByTaskId").value(blocker));
    }

    @Test
    void listReportsTheFlagForEveryTask() throws Exception {
        Long projectId = saveProject();
        long blocker = createTask(projectId, null, null, "zz-test-chan");
        long blocked = createTask(projectId, null, blocker, "zz-test-bi-chan");
        long free = createTask(projectId, null, null, "zz-test-tu-do");

        api.get(BASE + "?projectId=" + projectId)
                .andExpect(jsonPath("$[?(@.id == %s)].blocked", blocked).value(true))
                .andExpect(jsonPath("$[?(@.id == %s)].blocked", free).value(false))
                .andExpect(jsonPath("$[?(@.id == %s)].blocked", blocker).value(false))
                .andExpect(jsonPath("$[?(@.id == %s)].blockedByTitle", blocked).value("zz-test-chan"));
    }

    // ---- Dat, doi, go chan ----

    @Test
    void theBlockerCanBeChangedAndClearedByPut() throws Exception {
        long first = createTask(null, null, null, "zz-test-chan-1");
        long second = createTask(null, null, null, "zz-test-chan-2");
        long task = createTask(null, null, first, "zz-test-task");

        api.put(BASE + "/" + task, updateJson(null, null, second, "zz-test-task"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedByTaskId").value(second));

        // PUT thay toan bo: khong gui blockedByTaskId nghia la go chan.
        api.put(BASE + "/" + task, updateJson(null, null, null, "zz-test-task"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedByTaskId").doesNotExist())
                .andExpect(jsonPath("$.blocked").value(false));
    }

    @Test
    void manyTasksCanWaitForTheSameTask() throws Exception {
        long blocker = createTask(null, null, null, "zz-test-chan");

        createTask(null, null, blocker, "zz-test-1");
        createTask(null, null, blocker, "zz-test-2");
        // Khong co task nao bi tu choi: day la quan he nhieu-mot.
    }

    @Test
    void blockingAcrossProjectsAndTheInboxIsAllowed() throws Exception {
        Long firstProject = saveProject();
        Long secondProject = saveProject();
        long inInbox = createTask(null, null, null, "zz-test-inbox");
        long inFirst = createTask(firstProject, null, null, "zz-test-1");

        api.put(BASE + "/" + inFirst, updateJson(firstProject, null, inInbox, "zz-test-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedByTaskId").value(inInbox));
        createTask(secondProject, null, inFirst, "zz-test-2");
    }

    @Test
    void invalidBlockersAreBadRequests() throws Exception {
        long task = createTask(null, null, null, "zz-test-task");

        api.post(BASE, createJson(null, null, UNKNOWN_ID, "zz-test-moi")).andExpect(status().isBadRequest());
        api.put(BASE + "/" + task, updateJson(null, null, UNKNOWN_ID, "zz-test-task"))
                .andExpect(status().isBadRequest());
        // Tu chan chinh minh.
        api.put(BASE + "/" + task, updateJson(null, null, task, "zz-test-task"))
                .andExpect(status().isBadRequest());
    }

    // ---- Vong va cha-con ----

    @Test
    void cyclesAreRejectedAndLeaveNothingBehind() throws Exception {
        long a = createTask(null, null, null, "zz-test-a");
        long b = createTask(null, null, a, "zz-test-b");
        long c = createTask(null, null, b, "zz-test-c");

        // a cho b, b cho c, c cho a se khep vong.
        api.put(BASE + "/" + a, updateJson(null, null, c, "zz-test-a")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BLOCK_CYCLE"));
        // Vong thang: a cho b trong khi b da cho a.
        api.put(BASE + "/" + a, updateJson(null, null, b, "zz-test-a")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BLOCK_CYCLE"));

        api.get(BASE + "/" + a).andExpect(jsonPath("$.blockedByTaskId").doesNotExist());
    }

    @Test
    void aParentAndItsSubtaskCannotBlockEachOther() throws Exception {
        long parent = createTask(null, null, null, "zz-test-cha");
        long child = createTask(null, parent, null, "zz-test-con");
        long sibling = createTask(null, parent, null, "zz-test-anh-em");

        // Tao moi subtask bi chan boi cha.
        api.post(BASE, createJson(null, parent, parent, "zz-test-moi")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_CHILD_BLOCK"));
        // Sua: con cho cha, cha cho con.
        api.put(BASE + "/" + child, updateJson(null, parent, parent, "zz-test-con"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_CHILD_BLOCK"));
        api.put(BASE + "/" + parent, updateJson(null, null, child, "zz-test-cha"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PARENT_CHILD_BLOCK"));
        // Anh em cho nhau thi duoc.
        api.put(BASE + "/" + sibling, updateJson(null, parent, child, "zz-test-anh-em"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedByTaskId").value(child));
    }

    @Test
    void attachingASubtaskIsRejectedWhenItWouldCreateACycle() throws Exception {
        long parent = createTask(null, null, null, "zz-test-cha");
        long other = createTask(null, null, parent, "zz-test-khac");
        long task = createTask(null, null, other, "zz-test-task");

        // task cho other, other cho parent; gan task lam con cua parent thi parent cho task: vong.
        api.put(BASE + "/" + task, updateJson(null, parent, other, "zz-test-task"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BLOCK_CYCLE"));
        // Khong gan duoc thi van la task thuong.
        api.get(BASE + "/" + task).andExpect(jsonPath("$.parentTaskId").doesNotExist());
    }

    @Test
    void attachingIsRejectedWhenThePairAlreadyBlocksEachOther() throws Exception {
        long parent = createTask(null, null, null, "zz-test-cha");
        long blockedByParent = createTask(null, null, parent, "zz-test-1");
        long blockingParent = createTask(null, null, null, "zz-test-2");
        api.put(BASE + "/" + parent, updateJson(null, null, blockingParent, "zz-test-cha"))
                .andExpect(status().isOk());

        // Task dang cho cha thi khong thanh con cua cha.
        api.put(BASE + "/" + blockedByParent, updateJson(null, parent, parent, "zz-test-1"))
                .andExpect(status().isConflict());
        // Cha dang cho task nay thi task nay khong thanh con cua cha.
        api.put(BASE + "/" + blockingParent, updateJson(null, parent, null, "zz-test-2"))
                .andExpect(status().isConflict());
    }

    // ---- Xoa task chan (A3) ----

    @Test
    void deletingTheBlockerClearsTheBlockOfTheTasksWaitingForIt() throws Exception {
        long blocker = createTask(null, null, null, "zz-test-chan");
        long blocked = createTask(null, null, blocker, "zz-test-bi-chan");

        api.delete(BASE + "/" + blocker).andExpect(status().isNoContent());

        // DB dat blocked_by_task_id ve NULL (ON DELETE SET NULL); lam moi bo nho dem de doc lai tu DB.
        entityManager.flush();
        entityManager.clear();
        api.get(BASE + "/" + blocked)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blockedByTaskId").doesNotExist())
                .andExpect(jsonPath("$.blocked").value(false));
    }

    // ---- Ham phu ----

    private Long saveProject() {
        Project project = new Project();
        project.setName("zz-test-project");
        return projects.saveAndFlush(project).getId();
    }

    private long createTask(Long projectId, Long parentId, Long blockerId, String title) throws Exception {
        String body = api.post(BASE, createJson(projectId, parentId, blockerId, title))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(body, "$.id").longValue();
    }

    /** Ten trong test toan ky tu ASCII, khong can escape. */
    private static String createJson(Long projectId, Long parentId, Long blockerId, String title) {
        return "{\"projectId\":" + projectId + ",\"parentTaskId\":" + parentId + ",\"blockedByTaskId\":" + blockerId
                + ",\"title\":\"" + title + "\"}";
    }

    private static String updateJson(Long projectId, Long parentId, Long blockerId, String title) {
        return "{\"projectId\":" + projectId + ",\"parentTaskId\":" + parentId + ",\"blockedByTaskId\":" + blockerId
                + ",\"title\":\"" + title + "\",\"priority\":\"MEDIUM\"}";
    }
}
