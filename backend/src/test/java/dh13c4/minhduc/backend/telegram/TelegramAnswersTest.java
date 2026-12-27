package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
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
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ba lenh, cau xa giao va tin buoi sang tra dung nhu web (SRS TG1, QG3, QG4), qua DB that pis_test: cung mot du lieu,
 * so tung dong cua tin voi API cua trang Hom nay va trang Lich, dung ca thu tu lan so dem. Dong ho co dinh o nam 2032
 * va chay trong transaction cua test (tu rollback), nhu TodayControllerTest; du lieu con sot cua test khac cung hien o
 * ca hai ben nen khong lam lech.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TelegramAnswersTest {

    /** Thu Tu 14/07/2032, 03:00 UTC (10:00 gio Viet Nam). */
    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Autowired
    private TelegramAnswers answers;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private RecentTalk recentTalk;

    @Autowired
    private OwnerAccount owner;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;
    private ZoneId zone;
    private LocalDate today;

    @BeforeEach
    void prepare() throws Exception {
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
        zone = owner.zone();
        today = LocalDate.ofInstant(NOW, zone);

        long closed = archivedProject();
        long parent = save(task("zz-cha", null, TaskStatus.TODO, today.plusDays(3), "21:00"));
        save(task("zz-con", parent, TaskStatus.TODO, null, null));
        save(task("zz-qua-han-1", null, TaskStatus.TODO, today.minusDays(4), "23:59"));
        save(task("zz-qua-han-2", null, TaskStatus.IN_PROGRESS, today, "09:59"));
        save(task("zz-hom-nay-2", null, TaskStatus.TODO, today, "23:59"));
        save(task("zz-hom-nay-1", null, TaskStatus.TODO, today, "10:00"));
        save(task("zz-dang-lam", null, TaskStatus.IN_PROGRESS, null, null));
        save(task("zz-ngay-cuoi", null, TaskStatus.TODO, today.plusDays(7), "23:59"));
        save(task("zz-qua-xa", null, TaskStatus.TODO, today.plusDays(8), "00:00"));
        save(task("zz-da-xong", null, TaskStatus.DONE, today, "23:59"));
        Task hidden = task("zz-da-cat", null, TaskStatus.TODO, today.plusDays(1), "12:00");
        hidden.setProjectId(closed);
        save(hidden);
        long slide = save(task("zz-slide", null, TaskStatus.TODO, today.plusDays(2), "08:00"));
        saveEvent("zz-hop-nhom", today, "14:00", "15:00", slide);
        saveEvent("zz-chay-bo", today.plusDays(1), "05:30", "06:30", null);
        saveEvent("zz-thi", today.plusDays(2), "08:00", "10:00", null);
        saveEvent("zz-lich-xa", today.plusDays(8), "08:00", "10:00", null);
    }

    @Test
    void homnayMatchesTheTodayPage() throws Exception {
        String page = get("/api/today");

        String message = answer("/homnay");

        assertThat(message).startsWith("Hôm nay: Thứ Tư, 14/07/2032, 10:00\n");
        assertThat(section(message, "Sự kiện hôm nay")).isEqualTo(titles(page, "$.events[*].item.event.title"))
                .contains("zz-hop-nhom");
        assertThat(section(message, "Đến hạn hôm nay")).isEqualTo(titles(page, "$.dueToday[*].task.title"))
                .containsSubsequence("zz-hom-nay-1", "zz-hom-nay-2").doesNotContain("zz-da-xong");
        assertThat(section(message, "Đang làm")).isEqualTo(titles(page, "$.inProgress[*].task.title"))
                .contains("zz-dang-lam");
        assertThat(message)
                .contains("\nQuá hạn: " + overdueTitles(page).size() + ", xem /tre\n")
                .contains("\nXong trong 7 ngày: " + JsonPath.<Number>read(page, "$.doneLast7Days") + "\n")
                .contains("• 14:00–15:00: zz-hop-nhom\n   Task: zz-slide (hạn 16/07/2032 08:00)");
    }

    @Test
    void treListsEveryOverdueTaskOfTheTodayPage() throws Exception {
        long linked = save(task("zz-qua-han-0", null, TaskStatus.TODO, today.minusDays(9), "08:00"));
        saveEvent("zz-xem-lai", today, "16:00", "17:00", linked);
        List<String> expected = overdueTitles(get("/api/today"));

        String message = answer("/tre");

        assertThat(message).startsWith("Quá hạn: " + expected.size() + " việc, tính đến 10:00 Thứ Tư, 14/07/2032");
        assertThat(bullets(message.lines().toList())).containsExactlyInAnyOrderElementsOf(expected)
                .containsSubsequence("zz-qua-han-0", "zz-qua-han-1", "zz-qua-han-2");
        assertThat(message).contains("zz-qua-han-1 (hạn 10/07/2032 23:59)");
    }

    @Test
    void tuanMatchesTheCalendarPageForTheNextSevenDays() throws Exception {
        String agenda = get("/api/events/agenda?from=" + today.plusDays(1) + "&to=" + today.plusDays(7));

        String message = answer("/tuan");

        assertThat(message).startsWith("7 ngày tới: 15/07/2032 đến 21/07/2032\n");
        for (int offset = 1; offset <= 7; offset++) {
            LocalDate date = today.plusDays(offset);
            String day = "$.days[?(@.date == '" + date + "')]";
            List<String> expected = new ArrayList<>(titles(agenda, day + ".items[*].event.title"));
            expected.addAll(titles(agenda, day + ".tasks[?(!@.eventId)].task.task.title"));
            assertThat(section(message, date.format(DATE))).as("ngay %s", date).isEqualTo(expected);
        }
        // Viec gan su kien hom nay (T6) van hien o ngay han cua no, khac muc "7 ngay toi" cua trang Hom nay.
        assertThat(section(message, "16/07/2032")).contains("zz-thi", "zz-slide");
        assertThat(message).contains("zz-con (hạn 21:00, thuộc \"zz-cha\")", "zz-ngay-cuoi")
                .doesNotContain("zz-qua-xa", "zz-lich-xa", "zz-da-cat");
    }

    @Test
    void smallTalkUsesTheSameNumbersAsTheWeb() throws Exception {
        String page = get("/api/today");
        int due = titles(page, "$.dueToday[*].task.title").size();
        int late = overdueTitles(page).size();

        assertThat(answer("chào")).startsWith("Chào buổi sáng, cậu chủ.\nHôm nay cậu còn " + due + " việc, gần nhất là ")
                .contains("\nTiếp theo cậu có zz-hop-nhom lúc 14:00.\n")
                .endsWith("\nCó " + late + " việc đang trễ, khi nào rảnh cậu xem /tre.");
        assertThat(answer("ngủ ngon")).isEqualTo("Chúc cậu ngủ ngon.\nSáng mai cậu có zz-chay-bo lúc 05:30.");
    }

    /** QG7: nho loi noi cua hai ben de AI noi tiep duoc, khong nho so lieu vua doc tu so. */
    @Test
    void smallTalkIsRememberedWithoutTheNumbers() {
        recentTalk.clear();

        answer("chào");
        answer("/homnay");
        answer("ngủ ngon");

        assertThat(recentTalk.turns()).containsExactly(
                new RecentTalk.Turn("chào", "Chào buổi sáng, cậu chủ."),
                new RecentTalk.Turn("ngủ ngon", "Chúc cậu ngủ ngon."));
    }

    @Test
    void theNextJokeIsAnotherOne() {
        assertThat(List.of(answer("kể chuyện cười đi"), answer("kể nữa đi"), answer("kể nữa đi")))
                .doesNotHaveDuplicates();
    }

    @Test
    void anythingElseTheOwnerWritesIsAskedToTheAiAsTheOwner() {
        SecurityContextHolder.clearContext();
        List<String> askedAs = new ArrayList<>();
        QuestionAnswers ai = question -> {
            askedAs.add(SecurityContextHolder.getContext().getAuthentication().getName() + ": " + question);
            return new BotAnswer("AI trả lời", true, 7L);
        };

        assertThat(answers.answer(TelegramAsk.of(" chào, mai có gì không "), ai))
                .isEqualTo(new BotAnswer("AI trả lời", true, 7L));
        assertThat(answers.answer(TelegramAsk.of("/homnay"), ai)).satisfies(answer -> {
            assertThat(answer.text()).startsWith("Hôm nay: ");
            assertThat(answer.fromAi()).isFalse();
        });
        assertThat(answers.answer(TelegramAsk.of("cảm ơn"), ai)).satisfies(answer -> {
            assertThat(answer.text()).contains("cậu");
            assertThat(answer.fromAi()).isFalse();
        });

        assertThat(askedAs).containsExactly(adminUsername + ": chào, mai có gì không");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void aPictureOrAMistypedCommandIsNotAskedToTheAi() {
        for (String text : new String[] {null, "  ", "/homnay mai", "/tuna"}) {
            assertThat(answer(text)).as("%s", text).startsWith("Thưa cậu, câu này tôi chưa hiểu.").contains("\n/tre: ");
        }
    }

    @Test
    void theMorningMessageShowsTheSameSectionsAsHomnay() {
        String morning = answers.morning(false);
        String homnay = answer("/homnay");

        for (String heading : List.of("Sự kiện hôm nay", "Đến hạn hôm nay", "Đang làm")) {
            assertThat(section(morning, heading)).as(heading).isNotEmpty().isEqualTo(section(homnay, heading));
        }
        assertThat(morning).startsWith("Chào buổi sáng, cậu chủ. Hôm nay là Thứ Tư, 14/07/2032.\n");
    }

    @Test
    void theOwnerIsLoggedInOnlyWhileAnswering() {
        SecurityContextHolder.clearContext();

        answer("/homnay");
        answer("chào");
        answers.morning(false);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    // ---- Doc tin ----

    private String answer(String text) {
        return answers.answer(TelegramAsk.of(text), question -> {
            throw new AssertionError("Khong duoc hoi AI cau nay: " + question);
        }).text();
    }

    /** Viec qua han cua ca trang Hom nay: muc Qua han va viec qua han nam trong dong su kien (T6). */
    private static List<String> overdueTitles(String page) {
        return Stream.of("$.overdue[*].task.title", "$.events[?(@.task.overdue == true)].task.task.title")
                .flatMap(path -> titles(page, path).stream())
                .toList();
    }

    /** Ten o cac dong dau cham cua muc co tieu de chua heading, toi dong trong ke tiep. */
    private static List<String> section(String message, String heading) {
        List<String> lines = message.lines().skip(1).toList();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains(heading) && !lines.get(i).startsWith("•")) {
                List<String> rest = lines.subList(i + 1, lines.size());
                int end = rest.indexOf("");
                return bullets(end < 0 ? rest : rest.subList(0, end));
            }
        }
        return List.of();
    }

    /** "• 14:00–15:00: Họp" va "• Nộp CV (hạn 23:59)" deu chi lay ten. */
    private static List<String> bullets(List<String> lines) {
        return lines.stream()
                .filter(line -> line.startsWith("• "))
                .map(line -> line.replaceFirst("^• (Cả ngày: |[^ ]+( → [^:]+(:\\d\\d)?)?: (?=zz))?", "")
                        .replaceFirst(" \\(.*\\)$", ""))
                .toList();
    }

    private String get(String path) throws Exception {
        return api.get(path).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private static List<String> titles(String body, String path) {
        return JsonPath.read(body, path);
    }

    // ---- Du lieu mau ----

    private Task task(String title, Long parentTaskId, TaskStatus status, LocalDate dueDate, String dueTime) {
        Task task = TaskTestData.task(null, parentTaskId, status, 30);
        task.setTitle(title);
        task.setDueAt(dueDate == null ? null : at(dueDate, dueTime));
        return task;
    }

    private Instant at(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).atZone(zone).toInstant();
    }

    private long save(Task task) {
        return tasks.saveAndFlush(task).getId();
    }

    private void saveEvent(String title, LocalDate date, String start, String end, Long taskId) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle(title);
        event.setAllDay(false);
        event.setStartAt(at(date, start));
        event.setEndAt(at(date, end));
        event.setTaskId(taskId);
        events.saveAndFlush(event);
    }

    private long archivedProject() {
        Project project = new Project();
        project.setName("zz-test-project");
        project.setStatus(WorkStatus.ARCHIVED);
        return projects.saveAndFlush(project).getId();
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
