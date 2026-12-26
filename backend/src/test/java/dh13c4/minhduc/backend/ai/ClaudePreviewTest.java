package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.goal.Goal;
import dh13c4.minhduc.backend.goal.GoalRepository;
import dh13c4.minhduc.backend.memory.MemoryCreateRequest;
import dh13c4.minhduc.backend.memory.MemoryService;
import dh13c4.minhduc.backend.memory.MemorySource;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.tag.Tag;
import dh13c4.minhduc.backend.tag.TagRepository;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskRescheduleHistory;
import dh13c4.minhduc.backend.task.TaskRescheduleHistoryRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.OwnerAccount;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.json.JsonMapper;

/**
 * Ban xem truoc cua nut Hoi Claude (SRS H9): nhung gi co trong do la nhung gi se ra khoi nha, nen moi truong bi cam
 * deu duoc danh dau va tim trong ca phan hoi. Tao ban xem truoc khong bao gio goi Claude.
 */
@SpringBootTest(properties = "app.claude.enabled=true")
@AutoConfigureMockMvc
@Transactional
class ClaudePreviewTest {

    /** Thu Tu 14/07/2032, 03:00 UTC (10:00 gio Viet Nam). */
    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");
    private static final String TODAY = "Hôm nay: Thứ Tư, 14/07/2032, 10:00. "
            + "T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.";
    private static final int MAX_CHARS = 12_000;

    /** Moi truong bi cam mang mot dau rieng. */
    private static final String TASK_DESCRIPTION = "MAT-MO-TA-TASK";
    private static final String REASON = "MAT-LY-DO";
    private static final String PLACE = "MAT-DIA-DIEM";
    private static final String EVENT_DESCRIPTION = "MAT-MO-TA-SU-KIEN";
    private static final String MEMORY = "MAT-MEMORY";
    private static final String PROJECT_DESCRIPTION = "MAT-MO-TA-DU-AN";
    private static final String GOAL_DESCRIPTION = "MAT-MO-TA-MUC-TIEU";
    private static final List<String> OPENED_BY_THE_OWNER =
            List.of(TASK_DESCRIPTION, REASON, PLACE, EVENT_DESCRIPTION, MEMORY);
    private static final List<String> NEVER = List.of(PROJECT_DESCRIPTION, GOAL_DESCRIPTION);

    private static FakeWorker worker;

    @DynamicPropertySource
    static void useTheFakeWorker(DynamicPropertyRegistry registry) throws IOException {
        worker = new FakeWorker();
        registry.add("app.ai.worker-url", worker::baseUrl);
    }

    @AfterAll
    static void stopWorker() {
        worker.close();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GoalRepository goals;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private TaskRescheduleHistoryRepository reschedules;

    @Autowired
    private TagRepository tags;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private MemoryService memories;

    @Autowired
    private ClaudeRequestRepository requests;

    @Autowired
    private OwnerAccount owner;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private ZoneId zone;
    private LocalDate today;
    private long thesis;

    @BeforeEach
    void prepare() throws Exception {
        worker.reset();
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = owner.zone();
        today = LocalDate.ofInstant(NOW, zone);
        Goal goal = new Goal();
        goal.setName("zz-Ra trường");
        goal.setDescription(GOAL_DESCRIPTION);
        thesis = project("zz-Khóa luận", WorkStatus.ACTIVE, goals.saveAndFlush(goal).getId());
    }

    @AfterEach
    void aPreviewNeverReachesClaudeOrTheHomeModel() {
        assertThat(worker.consulted()).isEmpty();
        assertThat(worker.asked()).isEmpty();
    }

    // ---- Noi dung ----

    @Test
    void nothingButTheDayAndTheQuestionUnlessTheOwnerOpensMore() throws Exception {
        task("zz-Viết chương 3", task -> { });

        String body = preview(Map.of("question", "  zz-Nên học gì trước? "));

        assertThat(context(body)).isEqualTo(TODAY);
        assertThat(JsonPath.<String>read(body, "$.question")).isEqualTo("zz-Nên học gì trước?");
    }

    /** Cach ghi phai giu nhu 10 viec kho da do o buoc 3 (experiment/questions/hard.json). */
    @Test
    void aProjectIsWrittenTheWayItWasMeasured() throws Exception {
        long code = tag("zz-code");
        long testing = task("zz-Viết kiểm thử", task -> {
            task.setStatus(TaskStatus.IN_PROGRESS);
            task.setProgress(40);
            task.setDueAt(local(today.plusDays(2), "23:59"));
            task.setPriority(Priority.HIGH);
            task.setEstimatedMinutes(240);
            task.setActualMinutes(90);
            task.setTagIds(Set.of(code));
        });
        long chapter = task("zz-Viết chương 3", task -> task.setDueAt(local(today.plusDays(4), "17:00")));
        child("zz-Vẽ sơ đồ", chapter, task -> task.setDueAt(local(today.minusDays(3), "23:59")));
        child("zz-Viết mục 3.2", chapter, task -> task.setPriority(Priority.LOW));
        task("zz-Đưa lên máy chủ", task -> task.setBlockedByTaskId(testing));
        postponed(chapter, today.plusDays(1), today.plusDays(2), null);
        postponed(chapter, today.plusDays(2), today.plusDays(4), null);
        event("zz-Ca thực tập", today.plusDays(1), "08:30", today.plusDays(1), "17:30", event -> { });
        event("zz-Nhận áo", today.plusDays(2), "09:00", today.plusDays(2), "09:00", event -> { });
        event("zz-Xe khách", today.plusDays(3), "21:30", today.plusDays(4), "04:30", event -> { });
        allDay("zz-Đi Hà Giang", today.plusDays(5), today.plusDays(7));
        allDay("zz-Chụp kỷ yếu", today.plusDays(8), today.plusDays(8));

        String context = context(preview(Map.of("question", "zz", "openTasks", true, "calendar", true,
                "projectId", thesis)));

        assertThat(context).isEqualTo(TODAY + """


                Dự án: zz-Khóa luận (mục tiêu: zz-Ra trường).

                Việc chưa xong:
                - zz-Viết kiểm thử | đang làm 40% | hạn T6 16/7 | ưu tiên cao | ước tính 240 phút | thực tế 90 phút | nhãn: zz-code
                - zz-Viết chương 3 | chưa làm | hạn CN 18/7 17:00 | đã dời 2 lần
                  - zz-Vẽ sơ đồ | chưa làm | hạn CN 11/7 QUÁ HẠN
                  - zz-Viết mục 3.2 | chưa làm | hạn CN 18/7 17:00 (theo việc cha) | ưu tiên thấp
                - zz-Đưa lên máy chủ | chưa làm | phải chờ: zz-Viết kiểm thử

                Lịch từ T4 14/7 đến T4 28/7:
                - T5 15/7 08:30–17:30: zz-Ca thực tập
                - T6 16/7 09:00: zz-Nhận áo
                - T7 17/7 21:30–CN 18/7 04:30: zz-Xe khách
                - T2 19/7 đến T4 21/7, cả ngày: zz-Đi Hà Giang
                - T5 22/7, cả ngày: zz-Chụp kỷ yếu""");
    }

    @Test
    void everyProjectMeansTheActiveOnesAndTheInbox() throws Exception {
        long closed = project("zz-Dự án cũ", WorkStatus.ARCHIVED, null);
        task("zz-Viết chương 3", task -> { });
        task("zz-Mua vở", task -> task.setProjectId(null));
        task("zz-Việc bỏ dở", task -> task.setProjectId(closed));

        String context = context(preview(Map.of("question", "zz", "openTasks", true)));

        assertThat(context)
                .contains("Việc chưa xong của mọi dự án:",
                        "- zz-Viết chương 3 | chưa làm | dự án: zz-Khóa luận",
                        "- zz-Mua vở | chưa làm | dự án: chưa xếp")
                .doesNotContain("zz-Việc bỏ dở", "(mục tiêu:");
    }

    @Test
    void finishedWorkComesOnlyWhenAskedForWithTheOutcomeOfEachTask() throws Exception {
        long closed = project("zz-Dự án cũ", WorkStatus.COMPLETED, null);
        finished("zz-Đúng hạn", thesis, today.minusDays(10), "12:00", today.minusDays(10));
        finished("zz-Trễ", closed, today.minusDays(5), "12:00", today.minusDays(6));
        finished("zz-Không hạn", thesis, today.minusDays(20), "12:00", null);
        finished("zz-Quá cũ", thesis, today.minusDays(61), "12:00", today.minusDays(61));

        task("zz-Đang mở", task -> { });

        assertThat(context(preview(Map.of("question", "zz", "openTasks", true, "calendar", true))))
                .doesNotContain("zz-Trễ", "Việc đã xong");
        String context = context(preview(Map.of("question", "zz", "finishedTasks", true)));

        assertThat(context).isEqualTo(TODAY + """


                Việc đã xong trong 60 ngày qua, mới nhất trước:
                - zz-Trễ | xong trễ | hạn T5 8/7 | dự án: zz-Dự án cũ
                - zz-Đúng hạn | xong đúng hạn | hạn CN 4/7 | dự án: zz-Khóa luận
                - zz-Không hạn | xong | dự án: zz-Khóa luận""");
    }

    @Test
    void aFinishedSubtaskNamesItsParentAndTheParentItselfIsNotCounted() throws Exception {
        long chapter = finished("zz-Viết chương 2", thesis, today.minusDays(1), "12:00", today);
        child("zz-Mục 2.1", chapter, task -> {
            task.setStatus(TaskStatus.DONE);
            task.setProgress(100);
            task.setCompletedAt(local(today.minusDays(2), "12:00"));
        });

        String context = context(preview(Map.of("question", "zz", "finishedTasks", true, "projectId", thesis)));

        assertThat(context).contains("- zz-Mục 2.1 | xong đúng hạn | hạn T4 14/7 (theo việc cha) | thuộc việc: zz-Viết chương 2")
                .doesNotContain("- zz-Viết chương 2");
    }

    @Test
    void anEmptyProjectSaysSo() throws Exception {
        String context = context(preview(
                Map.of("question", "zz", "openTasks", true, "finishedTasks", true, "projectId", thesis)));

        assertThat(context).contains("Việc chưa xong: không có", "Việc đã xong trong 60 ngày qua, mới nhất trước: không có");
    }

    /** Chi mo lich thi khong lo ten viec hay ten Project nao. */
    @Test
    void theCalendarAloneSaysNothingAboutTheTasks() throws Exception {
        task("zz-Nộp quyển", task -> task.setDueAt(local(today.plusDays(30), "23:59")));
        event("zz-Họp", today.plusDays(1), "09:00", today.plusDays(1), "10:00", event -> { });

        assertThat(context(preview(Map.of("question", "zz", "calendar", true, "projectId", thesis))))
                .isEqualTo(TODAY + "\n\nLịch từ T4 14/7 đến T4 28/7:\n- T5 15/7 09:00–10:00: zz-Họp");
    }

    /** Lich di toi han xa nhat cua cac viec, nhung khong qua 60 ngay; ngay o nam khac thi ghi ca nam. */
    @Test
    void theCalendarReachesTheLastDueDateButNotForever() throws Exception {
        task("zz-Nộp quyển", task -> task.setDueAt(local(today.plusDays(30), "23:59")));
        assertThat(context(preview(Map.of("question", "zz", "openTasks", true, "calendar", true, "projectId",
                thesis))))
                .contains("Lịch từ T4 14/7 đến T6 13/8");

        task("zz-Thi lại", task -> task.setDueAt(local(today.plusDays(400), "23:59")));
        assertThat(context(preview(Map.of("question", "zz", "openTasks", true, "calendar", true, "projectId",
                thesis))))
                .contains("Lịch từ T4 14/7 đến CN 12/9", "zz-Thi lại | chưa làm | hạn T5 18/8/2033");
    }

    /** Moi muc mot dong, vi chu bo tung dong o man xem truoc: xuong dong trong noi dung thi phan sau se con sot lai. */
    @Test
    void everythingAboutOneItemStaysOnOneLine() throws Exception {
        task("zz-Dòng một\ndòng hai", task -> task.setDescription("zz-mô tả một\r\n\r\nmô tả hai"));
        long memory = memory("zz-nhớ một\nnhớ hai");

        String context = context(preview(Map.of("question", "zz", "openTasks", true, "projectId", thesis,
                "taskDescriptions", true, "memoryIds", List.of(memory))));

        assertThat(context.lines()).contains(
                "- zz-Dòng một dòng hai | chưa làm", "  (mô tả: zz-mô tả một mô tả hai)", "- zz-nhớ một nhớ hai");
    }

    // ---- Nhung gi khong duoc ra khoi nha ----

    @Test
    void theClosedFieldsStayHomeByDefault() throws Exception {
        markEveryField();

        String body = preview(Map.of(
                "question", "zz", "openTasks", true, "finishedTasks", true, "calendar", true));

        assertThat(body).contains("zz-Việc có dấu", "zz-Sự kiện có dấu", "đã dời 1 lần")
                .doesNotContain(OPENED_BY_THE_OWNER).doesNotContain(NEVER);
        assertThat(body).doesNotContain(adminUsername, "password", "chat_id", "chatId");
    }

    @ParameterizedTest
    @CsvSource({"taskDescriptions, MAT-MO-TA-TASK", "rescheduleReasons, MAT-LY-DO"})
    void aSwitchOpensOnlyItsOwnField(String option, String opened) throws Exception {
        markEveryField();

        String context = context(preview(Map.of("question", "zz", "openTasks", true, "calendar", true,
                option, true)));

        assertThat(OPENED_BY_THE_OWNER).filteredOn(context::contains).containsExactly(opened);
        assertThat(context).doesNotContain(NEVER);
    }

    @Test
    void theEventSwitchOpensThePlaceAndTheDescription() throws Exception {
        markEveryField();

        String context = context(preview(Map.of("question", "zz", "openTasks", true, "calendar", true,
                "eventDetails", true)));

        assertThat(context).contains("zz-Sự kiện có dấu (địa điểm: MAT-DIA-DIEM; mô tả: MAT-MO-TA-SU-KIEN)");
        assertThat(OPENED_BY_THE_OWNER).filteredOn(context::contains).containsExactly(PLACE, EVENT_DESCRIPTION);
        assertThat(context).doesNotContain(NEVER);
    }

    @Test
    void onlyTheChosenMemoriesAreSent() throws Exception {
        markEveryField();
        long chosen = memory("zz-Tiệm in đóng cửa lúc 18h");

        String context = context(preview(Map.of("question", "zz", "memoryIds", List.of(chosen))));

        assertThat(context).isEqualTo(TODAY + "\n\nĐiều cần biết thêm:\n- zz-Tiệm in đóng cửa lúc 18h");
    }

    @Test
    void evenWithEverythingOpenSomeFieldsNeverLeave() throws Exception {
        long memory = markEveryField();

        String context = context(preview(Map.of("question", "zz", "projectId", thesis, "openTasks", true,
                "finishedTasks", true, "calendar", true, "taskDescriptions", true, "rescheduleReasons", true,
                "eventDetails", true, "memoryIds", List.of(memory))));

        assertThat(context).contains(OPENED_BY_THE_OWNER).doesNotContain(NEVER);
    }

    // ---- Tran kich thuoc ----

    @Test
    void whenItIsTooLongTheUrgentWorkStaysAndTheRestIsCounted() throws Exception {
        String padding = " " + "x".repeat(180);
        for (int i = 0; i < 40; i++) {
            int day = i;
            task("zz-SAU-" + i + padding, task -> task.setDueAt(local(today.plusDays(20 + day), "23:59")));
        }
        for (int i = 0; i < 20; i++) {
            task("zz-DANGLAM-" + i + padding, task -> {
                task.setStatus(TaskStatus.IN_PROGRESS);
                task.setProgress(10);
            });
            task("zz-GAN-" + i + padding, task -> task.setDueAt(local(today.plusDays(14), "23:59")));
            task("zz-TRE-" + i + padding, task -> task.setDueAt(local(today.minusDays(1), "23:59")));
        }

        String body = preview(Map.of("question", "zz", "openTasks", true, "projectId", thesis));
        String context = context(body);

        assertThat(count(context, "zz-TRE-")).isEqualTo(20);
        assertThat(count(context, "zz-GAN-")).isEqualTo(20);
        assertThat(count(context, "zz-DANGLAM-")).isBetween(1, 19);
        assertThat(count(context, "zz-SAU-")).isZero();
        int kept = 40 + count(context, "zz-DANGLAM-");
        assertThat(context).contains("\n(còn " + (100 - kept) + " việc nữa, không ghi vì bản gửi đã đủ dài)");
        assertThat(context.length()).isBetween(MAX_CHARS - 1500, MAX_CHARS);
        assertThat(JsonPath.<Integer>read(body, "$.tokens")).isLessThanOrEqualTo(8000);
    }

    /** Chu mo viec da xong la de hoi ve chung, nen chung khong duoc nhuong cho cho viec con xa han. */
    @Test
    void finishedWorkIsKeptBeforeFarOffWorkAndNewerBeforeOlder() throws Exception {
        String padding = " " + "x".repeat(180);
        for (int i = 0; i < 40; i++) {
            task("zz-SAU-" + i + padding, task -> task.setDueAt(local(today.plusDays(30), "23:59")));
        }
        for (int i = 0; i < 50; i++) {
            finished("zz-XONG-" + (i < 45 ? "MOI-" : "CU-") + i + padding, thesis, today.minusDays(1 + i), "12:00", null);
        }

        String context = context(preview(Map.of(
                "question", "zz", "openTasks", true, "finishedTasks", true, "projectId", thesis)));

        assertThat(count(context, "zz-XONG-MOI-")).isEqualTo(45);
        assertThat(count(context, "zz-SAU-")).isLessThan(5);
    }

    /** Truong hop dai nhat: cau hoi het co, moi thu deu mo. Van khong vuot tran. */
    @Test
    void theLongestRequestStillFits() throws Exception {
        String question = "q".repeat(ClaudePreviewRequest.MAX_QUESTION);
        List<Long> chosen = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            chosen.add(memory("zz-" + i + " " + "m".repeat(900)));
        }
        markEveryField();

        String body = preview(Map.of("question", question, "openTasks", true, "finishedTasks", true,
                "calendar", true, "memoryIds", chosen));

        assertThat(JsonPath.<Integer>read(body, "$.tokens")).isLessThanOrEqualTo(8000);
        assertThat(context(body)).containsPattern("\\(còn \\d+ điều nữa, không ghi vì bản gửi đã đủ dài\\)");
        api.post("/api/ai/claude-requests", json(Map.of("question", question + "q"))).andExpect(status().isBadRequest());
    }

    @Test
    void thePreviewTellsWhatItMayCost() throws Exception {
        String body = preview(Map.of("question", "x".repeat(1500 - TODAY.length() - 2)));

        assertThat(JsonPath.<Integer>read(body, "$.tokens")).isEqualTo(1000);
        // 1.000 token vao gia 2 USD mot trieu, va toi da 8.000 token ra gia 10 USD mot trieu.
        assertThat(JsonPath.<Double>read(body, "$.maxUsd")).isEqualTo(0.082);
        assertThat(JsonPath.<Integer>read(body, "$.sendsLeft")).isEqualTo(10);
    }

    // ---- Ban nhap ----

    @Test
    void aNewPreviewReplacesTheOldOne() throws Exception {
        int first = JsonPath.read(preview(Map.of("question", "zz-một")), "$.id");
        int second = JsonPath.read(preview(Map.of("question", "zz-hai")), "$.id");

        api.get("/api/ai/claude-requests/" + first).andExpect(status().isNotFound());
        api.get("/api/ai/claude-requests/" + second).andExpect(jsonPath("$.status").value("DRAFT"));
        assertThat(requests.findAll()).filteredOn(row -> row.getStatus() == ClaudeStatus.DRAFT).hasSize(1);
    }

    @Test
    void aCancelledPreviewIsGoneAndNeverShowsInTheHistory() throws Exception {
        int id = JsonPath.read(preview(Map.of("question", "zz")), "$.id");
        api.get("/api/ai/claude-requests").andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.requests[?(@.id == " + id + ")]").isEmpty());

        api.delete("/api/ai/claude-requests/" + id).andExpect(status().isNoContent());

        api.get("/api/ai/claude-requests/" + id).andExpect(status().isNotFound());
    }

    @Test
    void aBlankQuestionOrAnUnknownProjectIsRejected() throws Exception {
        api.post("/api/ai/claude-requests", json(Map.of("question", "  "))).andExpect(status().isBadRequest());
        api.post("/api/ai/claude-requests", json(Map.of("question", "zz", "openTasks", true, "projectId", 999_999_999)))
                .andExpect(status().isNotFound());
    }

    /** Thieu cong tac nao cung bi tu choi: PIS khong tu doan chu co cho Claude xem hay khong. */
    @Test
    void everySwitchMustBeSaid() throws Exception {
        String whole = json(Map.of("question", "zz"));
        for (String option : List.of("openTasks", "finishedTasks", "calendar", "taskDescriptions",
                "rescheduleReasons", "eventDetails", "memoryIds")) {
            Map<String, Object> request = JsonPath.parse(whole).delete("$." + option).json();

            api.post("/api/ai/claude-requests", JsonMapper.builder().build().writeValueAsString(request))
                    .andExpect(status().isBadRequest());
        }
    }

    // ---- Ham phu ----

    /** Moi truong ma PIS co deu mang mot dau rieng; tra ve id cua Memory. */
    private long markEveryField() {
        long marked = task("zz-Việc có dấu", task -> task.setDescription(TASK_DESCRIPTION));
        postponed(marked, today.plusDays(1), today.plusDays(2), REASON);
        finished("zz-Xong có dấu", thesis, today.minusDays(1), "12:00", today);
        event("zz-Sự kiện có dấu", today.plusDays(1), "09:00", today.plusDays(1), "10:00", event -> {
            event.setLocation(PLACE);
            event.setDescription(EVENT_DESCRIPTION);
        });
        return memory(MEMORY);
    }

    private String preview(Map<String, Object> request) throws Exception {
        return body(api.post("/api/ai/claude-requests", json(request)).andExpect(status().isCreated()));
    }

    /** Moi cong tac dong, tru nhung gi test mo. */
    private static String json(Map<String, Object> opened) {
        Map<String, Object> request = new HashMap<>(Map.of("openTasks", false, "finishedTasks", false,
                "calendar", false, "taskDescriptions", false, "rescheduleReasons", false, "eventDetails", false,
                "memoryIds", List.of()));
        request.putAll(opened);
        return JsonMapper.builder().build().writeValueAsString(request);
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String context(String body) {
        return JsonPath.read(body, "$.context");
    }

    private static int count(String text, String part) {
        return StringUtils.countOccurrencesOf(text, part);
    }

    private long project(String name, WorkStatus status, Long goalId) {
        Project project = new Project();
        project.setName(name);
        project.setDescription(PROJECT_DESCRIPTION);
        project.setStatus(status);
        project.setGoalId(goalId);
        if (status == WorkStatus.COMPLETED) {
            project.setCompletedAt(NOW);
        }
        return projects.saveAndFlush(project).getId();
    }

    private long task(String title, Consumer<Task> more) {
        return child(title, null, more);
    }

    private long child(String title, Long parentId, Consumer<Task> more) {
        Task task = TaskTestData.task(thesis, parentId, TaskStatus.TODO, 0);
        task.setTitle(title);
        more.accept(task);
        return tasks.saveAndFlush(task).getId();
    }

    private long finished(String title, Long projectId, LocalDate doneDay, String doneTime, LocalDate dueDay) {
        return task(title, task -> {
            task.setProjectId(projectId);
            task.setStatus(TaskStatus.DONE);
            task.setProgress(100);
            task.setCompletedAt(local(doneDay, doneTime));
            task.setDueAt(dueDay == null ? null : local(dueDay, "23:59"));
        });
    }

    private void postponed(long taskId, LocalDate from, LocalDate to, String reason) {
        TaskRescheduleHistory row = new TaskRescheduleHistory();
        row.setTaskId(taskId);
        row.setOldDueAt(local(from, "23:59"));
        row.setNewDueAt(local(to, "23:59"));
        row.setReason(reason);
        reschedules.saveAndFlush(row);
    }

    private void event(String title, LocalDate startDay, String start, LocalDate endDay, String end,
            Consumer<CalendarEvent> more) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle(title);
        event.setStartAt(local(startDay, start));
        event.setEndAt(local(endDay, end));
        more.accept(event);
        events.saveAndFlush(event);
    }

    private void allDay(String title, LocalDate from, LocalDate to) {
        event(title, from, "00:00", to.plusDays(1), "00:00", event -> event.setAllDay(true));
    }

    private long tag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tags.saveAndFlush(tag).getId();
    }

    private long memory(String content) {
        return memories.create(new MemoryCreateRequest(content, MemorySource.MANUAL)).id();
    }

    private Instant local(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).atZone(zone).toInstant();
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
