package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trang Tro ly tu dau toi cuoi (SRS H1 den H4, H11, QG5) voi worker gia va DB that pis_test: cau tra loi phai lay dung
 * so lieu cua web, va dem duoc so lan hoi 4B. Dong ho co dinh o nam 2032 va chay trong transaction cua test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChatControllerTest {

    /** Thu Tu 14/07/2032, 03:00 UTC (10:00 gio Viet Nam). */
    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");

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
    private TaskRepository tasks;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private AiLogRepository logs;

    @Autowired
    private JdbcTemplate jdbc;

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
    private long house;

    @BeforeEach
    void prepare() throws Exception {
        worker.reset();
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = owner.zone();
        today = LocalDate.ofInstant(NOW, zone);
        thesis = project("zz-khoa-luan");
        house = project("zz-nha-tro");
    }

    // ---- AGENDA ----

    @Test
    void agendaShowsTheEventsAndDueTasksOfTheDayThatWasAsked() throws Exception {
        event("zz-hop", house, today.plusDays(1), "09:00", "10:30", "Phòng 305", null);
        event("zz-hom-khac", house, today.plusDays(2), "09:00", "10:00", null, null);
        task("zz-nop-bai", thesis, null, TaskStatus.TODO, today.plusDays(1), "23:59");
        worker.slip("mai có gì không", "[{\"fn\":\"AGENDA\",\"project\":null}]");

        String body = ask("mai có gì k");

        assertThat(understood(body)).containsExactly("lịch và việc có hạn Thứ Năm, 15/07/2032");
        assertThat(JsonPath.<String>read(body, "$.answers[0].from")).isEqualTo("2032-07-15");
        assertThat(JsonPath.<String>read(body, "$.answers[0].to")).isEqualTo("2032-07-15");
        assertThat(text(body)).startsWith("Thứ Năm, 15/07/2032\n")
                .contains("\n• 09:00–10:30: zz-hop (Phòng 305)", "\n• zz-nop-bai (hạn 23:59)")
                .doesNotContain("zz-hom-khac");
        assertThat(worker.asked()).singleElement().satisfies(call -> {
            assertThat(call.question()).isEqualTo("mai có gì không");
            assertThat(call.projects()).containsSubsequence("zz-khoa-luan", "zz-nha-tro");
            assertThat(call.timeoutSeconds()).isBetween(10.0, 20.0);
        });
    }

    @Test
    void agendaOfAProjectKeepsItsTaskEvenWhenTheEventBelongsElsewhere() throws Exception {
        long slide = task("zz-slide", thesis, null, TaskStatus.TODO, today.plusDays(1), "08:00");
        event("zz-hop-chung", null, today.plusDays(1), "09:00", "10:00", null, slide);
        event("zz-gap-co", thesis, today.plusDays(1), "14:00", "15:00", null, null);
        worker.slip("mai khóa luận có gì", "[{\"fn\":\"AGENDA\",\"project\":\"zz-khoa-luan\"}]");

        String body = ask("mai khóa luận có gì");

        assertThat(understood(body)).containsExactly("lịch và việc có hạn Thứ Năm, 15/07/2032, dự án zz-khoa-luan");
        assertThat(JsonPath.<Number>read(body, "$.answers[0].projectId").longValue()).isEqualTo(thesis);
        assertThat(text(body)).isEqualTo("""
                Thứ Năm, 15/07/2032
                • 14:00–15:00: zz-gap-co
                • zz-slide (hạn 08:00)""");
    }

    @Test
    void anUndatedAgendaSaysWhichDaysItAssumed() throws Exception {
        worker.slip("sắp tới nhà trọ có gì", "[{\"fn\":\"AGENDA\",\"project\":\"zz-nha-tro\"}]");

        String body = ask("sắp tới nhà trọ có gì");

        assertThat(understood(body)).containsExactly(
                "lịch và việc có hạn từ 14/07/2032 đến 13/08/2032 (câu hỏi không nói ngày), dự án zz-nha-tro");
        assertThat(text(body)).isEqualTo("Không có sự kiện hay việc có hạn.");
    }

    @Test
    void aSpanLongerThanTheCalendarAllowsIsCutInsteadOfFailing() throws Exception {
        worker.slip("20 tháng tới có gì", "[{\"fn\":\"AGENDA\",\"project\":\"zz-nha-tro\"}]");
        worker.slip("20 tháng qua xong mấy việc", "[{\"fn\":\"STATS\"}]");

        assertThat(understood(ask("20 tháng tới có gì"))).containsExactly(
                "lịch và việc có hạn từ 15/07/2032 đến 15/07/2033, dự án zz-nha-tro");
        assertThat(understood(ask("20 tháng qua xong mấy việc"))).containsExactly(
                "số liệu từ 15/07/2031 đến 14/07/2032");
    }

    // ---- TODAY, STATS, TASKS ----

    @Test
    void todayListsEveryOverdueTaskNotJustTheCount() throws Exception {
        task("zz-tre-1", null, null, TaskStatus.TODO, today.minusDays(4), "23:59");
        task("zz-hom-nay", null, null, TaskStatus.TODO, today, "21:00");
        task("zz-dang-lam", null, null, TaskStatus.IN_PROGRESS, null, null);
        worker.slip("việc nào đang trễ", "[{\"fn\":\"TODAY\"}]");

        String body = ask("việc nào đang trễ");

        String page = api.get("/api/today").andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> overdue = JsonPath.read(page, "$.overdue[*].task.title");
        assertThat(understood(body)).containsExactly("việc hôm nay, Thứ Tư, 14/07/2032");
        assertThat(text(body)).contains("\nQuá hạn: " + overdue.size() + "\n",
                "\n• zz-tre-1 (hạn 10/07/2032 23:59)", "\n• zz-hom-nay (hạn 21:00)", "\n• zz-dang-lam (đang làm 30%)",
                "\nXong trong 7 ngày: " + JsonPath.<Number>read(page, "$.doneLast7Days"));
    }

    @Test
    void statsAreTheNumbersOfTheDashboard() throws Exception {
        for (int i = 1; i <= 3; i++) {
            done("zz-dung-han-" + i, null, today.minusDays(3), "20:00", today.minusDays(3), "23:59");
        }
        done("zz-xong-tre-1", null, today.minusDays(1), "20:00", today.minusDays(5), "23:59");
        done("zz-xong-tre-2", null, today.minusDays(1), "20:00", today.minusDays(4), "23:59");
        long postponed = done("zz-da-doi", null, today.minusDays(2), "20:00", today.minusDays(2), "23:59");
        jdbc.update("insert into core.task_reschedule_history (task_id, old_due_at, new_due_at, created_at)"
                        + " values (?, ?, ?, ?)",
                postponed, Timestamp.from(local(today.minusDays(6), "23:59")),
                Timestamp.from(local(today.minusDays(2), "23:59")), Timestamp.from(NOW.minus(Duration.ofDays(6))));
        worker.slip("7 ngày qua xong mấy việc", "[{\"fn\":\"STATS\"}]");

        String body = ask("7 ngày qua xong mấy việc");

        String page = api.get("/api/dashboard?from=2032-07-08&to=2032-07-14")
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        int notPostponed = JsonPath.read(page, "$.outcomes.onTimeNotPostponed");
        int afterPostponing = JsonPath.read(page, "$.outcomes.onTimePostponed");
        int late = JsonPath.read(page, "$.outcomes.late");
        assertThat(List.of(notPostponed, afterPostponing, late)).as("ba nhom phai khac so").doesNotHaveDuplicates();
        assertThat(understood(body)).containsExactly("số liệu từ 08/07/2032 đến 14/07/2032");
        assertThat(text(body)).startsWith("Xong: " + JsonPath.<Integer>read(page, "$.flow.done") + " việc\n").contains(
                "\nĐúng hạn: " + (notPostponed + afterPostponing) + "/"
                        + JsonPath.<Integer>read(page, "$.outcomes.denominator"),
                "\n• Đúng hạn, chưa dời: " + notPostponed + "\n• Đúng hạn, đã dời: " + afterPostponing
                        + "\n• Xong trễ: " + late + "\n",
                "\nDời hạn: " + JsonPath.<Integer>read(page, "$.postponements.count") + " lần, ",
                "\n• zz-da-doi: 1 lần");
    }

    @Test
    void statsWithoutAnyDeadlineSaysSoInsteadOfZeroOutOfZero() throws Exception {
        worker.slip("ngày 1/1/2020 xong mấy việc", "[{\"fn\":\"STATS\"}]");

        assertThat(text(ask("ngày 1/1/2020 xong mấy việc"))).isEqualTo("""
                Xong: 0 việc
                Tạo mới: 0 việc
                Hủy: 0 việc

                Đúng hạn: chưa có hạn nào trong kỳ có kết quả

                Dời hạn: 0 lần, 0 việc""");
    }

    @Test
    void tasksOfAProjectNestSubtasksAndCountOnlyLeaves() throws Exception {
        long chapter = task("zz-chuong-2", thesis, null, TaskStatus.IN_PROGRESS, today.minusDays(1), "23:59");
        task("zz-ve-hinh", thesis, chapter, TaskStatus.TODO, null, null);
        done("zz-ly-thuyet", chapter, today.minusDays(2), "09:00", null, null);
        task("zz-bia", thesis, null, TaskStatus.TODO, null, null);
        task("zz-bo", thesis, null, TaskStatus.CANCELLED, null, null);
        task("zz-viec-khac", house, null, TaskStatus.TODO, null, null);
        worker.slip("khóa luận còn thiếu gì", "[{\"fn\":\"TASKS\",\"project\":\"zz-khoa-luan\"}]");

        String body = ask("khóa luận còn thiếu gì");

        assertThat(understood(body)).containsExactly("các việc của dự án zz-khoa-luan");
        assertThat(text(body)).matches("Tiến độ: \\d+%\\n[\\s\\S]+").endsWith("""

                Đang mở: 2
                • zz-chuong-2 (hạn 13/07/2032 23:59, đang làm 30%), đang trễ
                   Việc con: zz-ve-hinh (hạn 13/07/2032 23:59), đang trễ
                • zz-bia

                Đã xong: 1
                • zz-ly-thuyet (xong 12/07/2032, thuộc "zz-chuong-2")""");
    }

    @Test
    void tasksWithoutAProjectAreGroupedByProjectWithInboxLast() throws Exception {
        task("zz-bia", thesis, null, TaskStatus.TODO, null, null);
        task("zz-dong-tien", house, null, TaskStatus.TODO, null, null);
        task("zz-inbox", null, null, TaskStatus.TODO, null, null);
        worker.slip("mình còn những việc gì", "[{\"fn\":\"TASKS\",\"project\":null}]");

        String body = ask("mình còn những việc gì");

        assertThat(understood(body)).containsExactly("các việc đang mở của mọi dự án");
        assertThat(text(body)).contains("zz-khoa-luan: 1\n• zz-bia\n\nzz-nha-tro: 1\n• zz-dong-tien\n")
                .containsPattern("\\nInbox: \\d+\\n[\\s\\S]*• zz-inbox");
    }

    // ---- NONE, SEARCH, hai y ----

    @Test
    void aQuestionOutsidePisIsAnsweredWithoutAskingTheModelAgain() throws Exception {
        String body = ask("tháng này mình tiêu bao nhiêu tiền");

        assertThat(text(body)).isEqualTo("Không biết: PIS chưa có dữ liệu này");
        assertThat(worker.asked()).hasSize(1);
    }

    @Test
    void aQuestionAboutTwoThingsGetsTwoAnswersInOrder() throws Exception {
        worker.slip("mai có lịch gì", "[{\"fn\":\"AGENDA\",\"project\":\"zz-nha-tro\"}]");
        worker.slip("cô Hạnh dặn gì", "[{\"fn\":\"SEARCH\",\"keyword\":\"lời dặn của cô Hạnh\"}]");

        String body = ask("mai có lịch gì, cô Hạnh dặn gì");

        assertThat(understood(body)).containsExactly(
                "lịch và việc có hạn Thứ Năm, 15/07/2032, dự án zz-nha-tro",
                "tìm \"lời dặn của cô Hạnh\" trong Memory");
        assertThat(worker.questions()).containsExactly("mai có lịch gì", "cô Hạnh dặn gì");
        assertThat(lastLog().getFunctions()).isEqualTo("AGENDA+SEARCH");
        assertThat(lastLog().getModelCalls()).isEqualTo(2);
    }

    // ---- Khong can AI ----

    @Test
    void commandsAndSmallTalkNeverReachTheModel() throws Exception {
        worker.failWith(503);
        long before = logs.count();

        String command = ask("/homnay");
        String talk = ask("cảm ơn nhé");

        assertThat(text(command)).startsWith("Hôm nay: Thứ Tư, 14/07/2032, 10:00\n");
        assertThat(text(talk)).containsPattern("thưa cậu|cậu chủ");
        assertThat(understood(command)).isEmpty();
        assertThat(worker.asked()).isEmpty();
        assertThat(logs.count()).isEqualTo(before);
    }

    // ---- Hong ----

    @Test
    void whenTheAiRestsThePageGetsAReasonItCanShow() throws Exception {
        worker.failWith(503);

        send("mai có gì").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_OFFLINE"));

        AiLog entry = lastLog();
        assertThat(entry.getOutcome()).isEqualTo(AiOutcome.OFFLINE);
        assertThat(entry.getFunctions()).isNull();
        assertThat(entry.getModel()).isNull();
        assertThat(entry.getModelCalls()).isZero();
    }

    @Test
    void aSlowModelIsReportedAsATimeout() throws Exception {
        worker.failWith(504);

        send("mai có gì").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_TIMEOUT"));

        assertThat(lastLog().getOutcome()).isEqualTo(AiOutcome.TIMEOUT);
    }

    // ---- Nhat ky, dau vao ----

    @Test
    void theLogKeepsTheCostAndNeverTheQuestion() throws Exception {
        worker.slip("mai nhà trọ có gì", "[{\"fn\":\"AGENDA\",\"project\":\"zz-nha-tro\"}]");

        ask("mai nhà trọ có gì");

        AiLog entry = lastLog();
        assertThat(entry.getAskedAt()).isEqualTo(NOW);
        assertThat(entry.getOutcome()).isEqualTo(AiOutcome.ANSWERED);
        assertThat(entry.getFunctions()).isEqualTo("AGENDA");
        assertThat(entry.getModel()).isEqualTo("mo-hinh-gia");
        assertThat(entry.getTokensIn()).isEqualTo(1000);
        assertThat(entry.getTokensOut()).isEqualTo(20);
        assertThat(entry.getDurationMs()).isBetween(0, 20_000);
    }

    @Test
    void anEmptyOrOverlongQuestionIsRejected() throws Exception {
        send(" ").andExpect(status().isBadRequest());
        send("a".repeat(501)).andExpect(status().isBadRequest());
        assertThat(worker.asked()).isEmpty();
    }

    @Test
    void askingNeedsAToken() throws Exception {
        mockMvc.perform(post("/api/ai/chat").contentType(MediaType.APPLICATION_JSON).content(json("mai có gì")))
                .andExpect(status().isUnauthorized());
    }

    // ---- Ham phu ----

    private String ask(String question) throws Exception {
        return send(question).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions send(String question) throws Exception {
        return api.post("/api/ai/chat", json(question));
    }

    private static String json(String question) {
        return "{\"question\":\"" + question + "\"}";
    }

    private static List<String> understood(String body) {
        return JsonPath.read(body, "$.answers[*].understood");
    }

    private static String text(String body) {
        return JsonPath.read(body, "$.answers[0].text");
    }

    private AiLog lastLog() {
        return logs.findAll().getLast();
    }

    private long project(String name) {
        Project project = new Project();
        project.setName(name);
        return projects.saveAndFlush(project).getId();
    }

    private long task(String title, Long projectId, Long parentId, TaskStatus status, LocalDate due, String time) {
        Task task = TaskTestData.task(projectId, parentId, status, 30);
        task.setTitle(title);
        task.setDueAt(due == null ? null : local(due, time));
        return tasks.saveAndFlush(task).getId();
    }

    /** Viec da xong luc doneDay doneTime, han dueDay dueTime (rong la khong han). Con cua khoa luan khi co cha. */
    private long done(
            String title, Long parentId, LocalDate doneDay, String doneTime, LocalDate dueDay, String dueTime) {
        Task task = TaskTestData.task(parentId == null ? null : thesis, parentId, TaskStatus.DONE, 100);
        task.setTitle(title);
        task.setCompletedAt(local(doneDay, doneTime));
        task.setDueAt(dueDay == null ? null : local(dueDay, dueTime));
        return tasks.saveAndFlush(task).getId();
    }

    private void event(
            String title, Long projectId, LocalDate date, String start, String end, String place, Long taskId) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle(title);
        event.setProjectId(projectId);
        event.setTaskId(taskId);
        event.setLocation(place);
        event.setAllDay(false);
        event.setStartAt(local(date, start));
        event.setEndAt(local(date, end));
        events.saveAndFlush(event);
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
