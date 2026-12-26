package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.support.TestAuth.authorizationHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.event.EventRequest;
import dh13c4.minhduc.backend.event.EventResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.support.ApiCalls;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.user.OwnerAccount;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Them, doi va dan bang tin nhan (SRS TG9) qua API cua trang Tro ly: chua bam Luu thi khong co gi doi, bam Luu thi ghi
 * dung nhu ban nhap va chi mot lan. Khong co worker nao chay, nen test nay cung la bang chung khong hoi AI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChangeControllerTest {

    /** Thu Tu 14/07/2032, 10:00 gio Viet Nam. */
    private static final Instant NOW = Instant.parse("2032-07-14T03:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MovingClock clock;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private EventService events;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OwnerAccount owner;

    @Value("${app.auth.admin-username}")
    private String adminUsername;

    @Value("${app.auth.admin-password}")
    private String adminPassword;

    private ApiCalls api;

    @BeforeEach
    void prepare() throws Exception {
        clock.now = NOW;
        api = new ApiCalls(mockMvc, authorizationHeader(mockMvc, adminUsername, adminPassword));
    }

    /** Test chay ngoai transaction ma hong giua chung thi van khong duoc de lai gi cho cac test sau. */
    @AfterEach
    void cleanUp() {
        jdbc.update("delete from core.calendar_event where title like 'Zz%'");
        jdbc.update("delete from ai.ai_log");
    }

    // ---- Them ----

    @Test
    void anEventIsWrittenOnlyAfterSaveAndOnlyOnce() throws Exception {
        String draft = say(
                "thêm lịch zz họp nhóm 15h đến 16h30 thứ Sáu, nhắc trước 30 phút, dặn mang laptop và bản in");

        assertThat(text(draft)).isEqualTo("""
                Tôi sẽ thêm vào lịch:
                • Zz họp nhóm
                   Thứ Sáu, 16/07/2032, 15:00–16:30
                   Nhắc: 14:30
                   Lời dặn: mang laptop và bản in""");
        assertThat(labels(draft)).containsExactly("Lưu", "Hủy");
        assertThat(count("calendar_event")).as("chua bam Luu").isZero();

        assertThat(text(press(draft, "Lưu"))).startsWith("Đã lưu.\n• Zz họp nhóm\n   Thứ Sáu, 16/07/2032");
        assertThat(text(press(draft, "Lưu"))).startsWith("Đã lưu.");
        assertThat(text(press(draft, "Hủy"))).as("da luu thi khong huy duoc nua").startsWith("Đã lưu.");

        Map<String, Object> event = jdbc.queryForMap("select * from core.calendar_event where title like 'Zz%'");
        assertThat(event).containsEntry("reminder_note", "mang laptop và bản in").containsEntry("is_all_day", false);
        assertThat(jdbc.queryForObject("select to_char(remind_at at time zone 'Asia/Ho_Chi_Minh', 'DD/MM HH24:MI')"
                + " from core.reminder where event_id = " + event.get("event_id"), String.class))
                .isEqualTo("16/07 14:30");
        assertThat(count("calendar_event")).isEqualTo(1);
    }

    @Test
    void cancellingWritesNothingAndCannotBeSavedLater() throws Exception {
        String draft = say("thêm việc zz mua giấy in 17h mai");

        assertThat(text(press(draft, "Hủy"))).isEqualTo("Đã hủy, tôi chưa ghi gì.");
        assertThat(text(press(draft, "Lưu"))).isEqualTo("Đã hủy, tôi chưa ghi gì.");

        assertThat(count("task")).isZero();
    }

    @Test
    void aTaskKeepsItsAutomaticReminderAndNeverGetsTheSameOneTwice() throws Exception {
        String draft = say("thêm việc zz nộp báo cáo hạn 17h mai, nhắc trước 1 tiếng, dặn kèm bảng điểm");

        assertThat(text(draft)).isEqualTo("""
                Tôi sẽ thêm việc vào Inbox:
                • Zz nộp báo cáo
                   Hạn: Thứ Năm, 15/07/2032, 17:00
                   Nhắc: 16:00 (tự động, trước hạn 1 giờ)
                   Lời dặn: kèm bảng điểm""");
        press(draft, "Lưu");

        assertThat(jdbc.queryForObject("select count(*) from core.reminder r join core.task t using (task_id)"
                + " where t.title like 'Zz%'", Integer.class)).isEqualTo(1);
    }

    @Test
    void aTaskWithoutADayHasNoDueAndADayWithoutATimeEndsAtNight() throws Exception {
        assertThat(text(say("thêm việc zz mua giấy"))).contains("Không có hạn").doesNotContain("Nhắc");
        assertThat(text(say("thêm việc zz mua giấy trước thứ Sáu"))).contains("Hạn: Thứ Sáu, 16/07/2032, 23:59");
    }

    /** Su kien khong co nhac tu dong nhu task: phai noi ro, khong thi chu tuong la se duoc nhac. */
    @Test
    void whatHeMightTakeForGrantedIsSaidInTheDraft() throws Exception {
        assertThat(text(say("thêm lịch zz họp nhóm 15h mai"))).isEqualTo("""
                Tôi sẽ thêm vào lịch:
                • Zz họp nhóm
                   Thứ Năm, 15/07/2032, 15:00
                   Chưa có giờ nhắc""");
        assertThat(text(say("thêm lịch zz họp nhóm 15h mỗi thứ Sáu"))).contains("chỉ ghi một lần này");
        assertThat(text(say("thêm lịch zz họp nhóm 9h hôm nay"))).contains("Lưu ý: lúc này đã qua.");
        assertThat(text(say("thêm việc zz họp nhóm 9h hôm nay"))).contains("Lưu ý: hạn này đã qua.");
    }

    @Test
    void whatIsMissingIsAskedBackWithoutAnyButton() throws Exception {
        for (String said : List.of("thêm lịch zz họp nhóm 15h", "thêm lịch zz họp nhóm mai", "thêm lịch zz họp 3h mai",
                "thêm việc zz họp, nhắc trước 30 phút", "thêm việc zz họp 17h",
                "thêm lịch zz sinh nhật cả ngày mai, nhắc trước 30 phút",
                "thêm lịch zz họp 11h hôm nay, nhắc trước 2 giờ",
                "dời zz không có mục này sang 17h")) {
            assertThat(JsonPath.<List<Object>>read(say(said), "$.answers[?(@.choices)]")).as(said).isEmpty();
        }
    }

    // ---- Doi ----

    @Test
    void movingAnEventKeepsItsLengthPlaceAndDescriptionAndShiftsTheReminder() throws Exception {
        EventResponse old = event("zz Họp nhóm", "2032-07-16", "15:00", "16:30");
        api.post("/api/events/" + old.id() + "/reminders", "{\"date\":\"2032-07-16\",\"time\":\"14:30\"}");

        String draft = say("dời zz hop nhom sang 17h");
        assertThat(text(draft)).isEqualTo("""
                Tôi sẽ đổi lịch:
                • zz Họp nhóm
                   Từ: Thứ Sáu, 16/07/2032, 15:00–16:30
                   Thành: Thứ Sáu, 16/07/2032, 17:00–18:30
                   Giờ nhắc đã đặt dời theo""");
        assertThat(saved(old.id())).isEqualTo(old);

        press(draft, "Lưu");

        EventResponse now = saved(old.id());
        assertThat(now.startTime()).isEqualTo(LocalTime.of(17, 0));
        assertThat(now.endTime()).isEqualTo(LocalTime.of(18, 30));
        assertThat(now.description()).isEqualTo("mo ta rieng");
        assertThat(now.location()).isEqualTo("phong 305");
        assertThat(jdbc.queryForObject("select to_char(remind_at at time zone 'Asia/Ho_Chi_Minh', 'HH24:MI')"
                + " from core.reminder where event_id = " + old.id(), String.class)).isEqualTo("16:30");
    }

    @Test
    void movingATaskGoesThroughTheRescheduleHistory() throws Exception {
        long id = task("zz Nộp hồ sơ", "2032-07-16T17:00");

        String draft = say("đổi hạn zz nộp hồ sơ sang thứ Hai");
        assertThat(text(draft)).contains("Từ: Thứ Sáu, 16/07/2032, 17:00", "Thành: Thứ Hai, 19/07/2032, 17:00");
        press(draft, "Lưu");

        assertThat(jdbc.queryForObject("select count(*) from core.task_reschedule_history where task_id = " + id,
                Integer.class)).isEqualTo(1);
    }

    @Test
    void whenSeveralItemsMatchTheOwnerPicksOneFirst() throws Exception {
        event("zz Họp nhóm", "2032-07-16", "15:00", "16:30");
        EventResponse second = event("zz Họp nhóm", "2032-07-20", "15:00", "16:30");
        event("zz Họp nhóm", "2032-07-01", "15:00", "16:30");

        String list = say("dời zz họp nhóm sang 17h");
        assertThat(text(list)).startsWith("Có 2 mục khớp").doesNotContain("01/07/2032");
        assertThat(labels(list)).containsExactly("1. 15:00 16/07", "2. 15:00 20/07");

        String draft = press(list, "2. 15:00 20/07");
        assertThat(text(draft)).contains("Thành: Thứ Ba, 20/07/2032, 17:00–18:30");
        assertThat(saved(second.id()).startTime()).as("chon muc chua phai la luu").isEqualTo(LocalTime.of(15, 0));

        press(draft, "Lưu");
        assertThat(saved(second.id()).startTime()).isEqualTo(LocalTime.of(17, 0));

        assertThat(labels(say("dời zz họp nhóm 16/7 sang 18h"))).as("noi ro ngay thi khong phai chon")
                .containsExactly("Lưu", "Hủy");
    }

    /** Cau chua chac la doi lich: co muc ten nhu vay thi hoi lai cho ro, khong co thi de AI doc (o day AI dang nghi). */
    @Test
    void aDoubtfulSentenceIsAskedBackOnlyWhenThereIsSuchAnItem() throws Exception {
        event("zz Họp nhóm", "2032-07-16", "15:00", "16:30");

        assertThat(text(say("chuyển zz họp nhóm sang 3h"))).startsWith("3h sáng hay 15h?");
        for (String said : List.of("Sửa zz lỗi xuất file. Ngày bị đổi thành tháng trước ngày sau.", "sửa zz xe 3h hay 5h",
                "chuyển zz nhà sang tuần sau")) {
            api.post("/api/ai/chat", "{\"question\":\"" + said + "\"}").andExpect(status().isServiceUnavailable());
        }
    }

    @Test
    void finishedTasksAreNeverFound() throws Exception {
        Task done = TaskTestData.task(null, null, TaskStatus.DONE, 100);
        done.setTitle("zz Nộp hồ sơ");
        tasks.saveAndFlush(done);

        assertThat(text(say("dời hạn zz nộp hồ sơ sang mai"))).startsWith("Tôi không thấy lịch sắp tới");
    }

    @Test
    void anItemChangedSinceTheDraftIsNotOverwritten() throws Exception {
        EventResponse old = event("zz Họp nhóm", "2032-07-16", "15:00", "16:30");
        String draft = say("dời zz họp nhóm sang 17h");
        signIn();
        events.update(old.id(), new EventRequest("zz Họp nhóm", null, null, null, null, null, false,
                old.startDate(), old.endDate(), LocalTime.of(8, 0), LocalTime.of(9, 0)));

        assertThat(text(press(draft, "Lưu"))).startsWith("Tôi chưa ghi gì: mục này đã đổi");

        assertThat(saved(old.id()).startTime()).isEqualTo(LocalTime.of(8, 0));
    }

    // ---- Dan ----

    @Test
    void aSecondNoteIsAddedBelowTheFirstOne() throws Exception {
        EventResponse old = event("zz Họp nhóm", "2032-07-16", "15:00", "16:30");

        String first = say("dặn zz họp nhóm: mang laptop");
        assertThat(text(first)).contains("Lời dặn: mang laptop", "Mục này chưa có giờ nhắc nên lời dặn chưa được gửi.");
        press(first, "Lưu");
        String second = say("dặn zz họp nhóm: mang thêm sạc, nhắc trước 30 phút");
        assertThat(text(second)).contains("Nhắc: 14:30", "Lời dặn: mang laptop", "mang thêm sạc")
                .doesNotContain("chưa có giờ nhắc");
        press(second, "Lưu");

        assertThat(saved(old.id()).reminderNote()).isEqualTo("mang laptop\nmang thêm sạc");
    }

    @Test
    void aNoteOnATaskChangesNothingElse() throws Exception {
        long id = task("zz Nộp hồ sơ", "2032-07-16T17:00");

        press(say("dặn việc zz nộp hồ sơ: mang bản gốc"), "Lưu");

        Map<String, Object> row = jdbc.queryForMap("select * from core.task where task_id = " + id);
        assertThat(row).containsEntry("reminder_note", "mang bản gốc").containsEntry("description", "mo ta rieng");
        assertThat(jdbc.queryForObject("select count(*) from core.task_reschedule_history where task_id = " + id,
                Integer.class)).isZero();
    }

    // ---- Ban nhap ----

    @Test
    void aDraftIsForgottenAfterFifteenMinutes() throws Exception {
        String draft = say("thêm việc zz mua giấy in");
        clock.now = NOW.plus(Duration.ofMinutes(15));

        assertThat(text(press(draft, "Lưu"))).startsWith("Bản này không còn");

        assertThat(count("task")).isZero();
    }

    /** Chay ngoai transaction cua test: lich da ghi phai duoc go lai khi buoc dat gio nhac hong. */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void aReminderThatPassedWhileHeWasReadingStopsTheWholeWrite() throws Exception {
        String draft = say("thêm lịch zz họp 10h40 hôm nay, nhắc trước 30 phút");
        clock.now = NOW.plus(Duration.ofMinutes(12));

        assertThat(text(press(draft, "Lưu"))).startsWith("Tôi chưa ghi gì");
        assertThat(count("calendar_event")).isZero();
    }

    // ---- Ham phu ----

    /** Loi goi API nao xong cung bo dang nhap, ma service lay mui gio cua tai khoan dang dang nhap. */
    private void signIn() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(adminUsername, null));
    }

    private EventResponse saved(long id) {
        signIn();
        return events.get(id);
    }

    private String say(String message) throws Exception {
        return api.post("/api/ai/chat", "{\"question\":\"" + message + "\"}").andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
    }

    private String press(String answer, String label) throws Exception {
        List<Map<String, String>> choices = JsonPath.read(answer, "$..choices[*]");
        Map<String, String> choice =
                choices.stream().filter(one -> one.get("label").equals(label)).findFirst().orElseThrow();
        return api.post("/api/ai/changes/" + choice.get("draftId"), "{\"action\":\"" + choice.get("action") + "\"}")
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String text(String answer) {
        return JsonPath.<List<String>>read(answer, "$..text").getFirst();
    }

    private static List<String> labels(String answer) {
        return JsonPath.read(answer, "$..choices[*].label");
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from core." + table + " where title like 'Zz%'", Integer.class);
    }

    private EventResponse event(String title, String day, String start, String end) throws Exception {
        Integer id = JsonPath.read(api.post("/api/events", """
                {"title":"%s","description":"mo ta rieng","location":"phong 305","allDay":false,"startDate":"%s",
                 "endDate":"%s","startTime":"%s","endTime":"%s"}""".formatted(title, day, day, start, end))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
        return saved(id.longValue());
    }

    private long task(String title, String due) throws Exception {
        Task task = TaskTestData.task(null, null, TaskStatus.TODO, 0);
        task.setTitle(title);
        task.setDescription("mo ta rieng");
        task.setDueAt(LocalDate.parse(due.substring(0, 10)).atTime(LocalTime.parse(due.substring(11)))
                .atZone(owner.zone()).toInstant());
        return tasks.saveAndFlush(task).getId();
    }

    /** Dong ho cua test, dat lai duoc. */
    static class MovingClock extends Clock {

        private Instant now = NOW;

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(now, zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @TestConfiguration
    static class ClockConfig {

        @Bean
        @Primary
        MovingClock movingClock() {
            return new MovingClock();
        }
    }
}
