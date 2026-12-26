package dh13c4.minhduc.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.jayway.jsonpath.JsonPath;
import dh13c4.minhduc.backend.ai.WhenReader.When;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Doc cau nho ghi so (SRS TG9): dung y, thieu thi hoi lai, va khong bao gio nuot mat mot cau hoi. */
class ChangeRequestTest {

    /** Chu nhat. */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", textBlock = """
            thêm lịch họp nhóm 15h đến 16h30 thứ Ba | ADD EVENT Họp nhóm / 29/12 15:00-16:30
            thêm lịch họp nhóm 15h đến 16h30 thứ Ba, nhắc trước 30 phút, dặn mang laptop và bản in | ADD EVENT Họp nhóm / 29/12 15:00-16:30 / nhắc PT30M / dặn mang laptop và bản in
            them lich hop nhom 15h den 16h30 thu ba, nhac truoc 30 phut, dan mang laptop | ADD EVENT Hop nhom / 29/12 15:00-16:30 / nhắc PT30M / dặn mang laptop
            PIS ơi, thêm giúp tôi lịch đi khám răng lúc 9h sáng mai nhé | ADD EVENT Đi khám răng / 28/12 09:00
            đặt lịch cà phê với Lan chiều mai 3h | ADD EVENT Cà phê với Lan / 28/12 15:00
            thêm lịch đá bóng 8h tối nay | ADD EVENT Đá bóng / 27/12 20:00
            thêm lịch đá bóng tối thứ Bảy lúc 7h rưỡi | ADD EVENT Đá bóng / 02/01 19:30
            thêm lịch học 3 đến 5h chiều t4 | ADD EVENT Học / 30/12 15:00-17:00
            thêm lịch học 3h chiều đến 5h mai | ADD EVENT Học / 28/12 15:00-17:00
            thêm lịch học 9h đến 3h mai | ADD EVENT Học / 28/12 09:00-15:00
            thêm lịch học 9h-11h ngày 5/1 | ADD EVENT Học / 05/01 09:00-11:00
            thêm lịch trực 22h đến 2h ngày 30/12 | ADD EVENT Trực / 30/12 22:00-02:00
            thêm lịch sinh nhật mẹ cả ngày 5/1 | ADD EVENT Sinh nhật mẹ / 05/01 cả ngày
            thêm lịch về quê từ 4/2 đến 10/2 | ADD EVENT Về quê / 04/02..10/02
            thêm lịch gặp chị Mai 15 giờ 30 phút ngày mai | ADD EVENT Gặp chị Mai / 28/12 15:30
            thêm họp lớp vào lịch 19h thứ Sáu | ADD EVENT Họp lớp / 01/01 19:00
            thêm lịch họp nhóm 05:30 mai | ADD EVENT Họp nhóm / 28/12 05:30
            lên lịch họp với cô Hạnh 9h thứ Năm tuần sau | ADD EVENT Họp với cô Hạnh / 31/12 09:00
            thêm lịch phỏng vấn công ty ABC 9h30 sáng thứ 3 tới | ADD EVENT Phỏng vấn công ty ABC / 29/12 09:30
            thêm lịch họp nhóm từ 15h đến 16h30 ngày 29 tháng 12 năm 2026 | ADD EVENT Họp nhóm / 29/12 15:00-16:30
            thêm lịch ăn cơm 19h mai tới nhà Lan | ADD EVENT Ăn cơm tới nhà Lan / 28/12 19:00
            thêm lịch học 9h thứ Năm 3 người | ADD EVENT Học 3 người / 31/12 09:00
            thêm lịch họp lúc 15 giờ 30 mai | ADD EVENT Họp / 28/12 15:30
            thêm lịch họp nhóm 9h 20 tháng 12 | ADD EVENT Họp nhóm / 20/12 09:00
            cho tôi thêm lịch họp nhóm 15h mai | ADD EVENT Họp nhóm / 28/12 15:00
            tôi muốn thêm lịch họp nhóm mai 15h nhé pis | ADD EVENT Họp nhóm / 28/12 15:00
            thêm lịch họp nhóm 15h mai đi | ADD EVENT Họp nhóm / 28/12 15:00
            thêm việc tiễn bạn đi | ADD TASK Tiễn bạn đi / -
            thêm lịch hẹn nha sĩ 14:00 30/12 | ADD EVENT Hẹn nha sĩ / 30/12 14:00
            thêm cuộc họp nhóm 15h mai | ADD EVENT Họp nhóm / 28/12 15:00
            thêm lịch họp nhóm 15h mỗi thứ Ba | ADD EVENT Họp nhóm / 29/12 15:00 / lặp lại
            thêm lịch họp nhóm 15h mai nhắc trước 30' dặn mang laptop | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc PT30M / dặn mang laptop
            thêm lịch họp nhóm 15h mai, nhắc trước 2 tiếng và dặn mang bút | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc PT2H / dặn mang bút
            thêm lịch họp nhóm 15h mai, nhắc trước 1 giờ 30 phút | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc PT1H30M
            thêm lịch họp nhóm 15h mai, nhắc tôi 30 phút trước | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc PT30M
            thêm lịch họp nhóm 15h mai, nhắc trước khi họp 15 phút | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc PT15M
            thêm lịch họp nhóm 15h mai, nhắc lúc 7h sáng hôm đó | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc lúc 07:00
            thêm lịch họp nhóm 15h mai, dặn mang laptop, nhắc lúc 14h | ADD EVENT Họp nhóm / 28/12 15:00 / nhắc lúc 14:00 / dặn mang laptop
            thêm lịch họp nhóm 15h mai, dặn nhắc Lan mang bút | ADD EVENT Họp nhóm / 28/12 15:00 / dặn nhắc Lan mang bút
            thêm lịch đón mẹ 15h mai, dặn nhớ nhắc trước 30 phút cho mẹ biết | ADD EVENT Đón mẹ / 28/12 15:00 / dặn nhớ nhắc trước 30 phút cho mẹ biết
            thêm việc làm bài cô dặn 9h mai | ADD TASK Làm bài cô dặn / 28/12 09:00
            thêm việc gọi chị Mai dặn em học bài | ADD TASK Gọi chị Mai dặn em học bài / -
            thêm việc nộp báo cáo hạn 17h thứ Sáu | ADD TASK Nộp báo cáo / 01/01 17:00
            thêm việc nộp báo cáo trước thứ Sáu | ADD TASK Nộp báo cáo / 01/01
            thêm việc: mua giấy in | ADD TASK Mua giấy in / -
            tạo task nhắc Lan nộp bài 9h mai | ADD TASK Nhắc Lan nộp bài / 28/12 09:00
            thêm việc gọi thợ sửa máy lạnh 9h ngày mai, nhắc lúc 7h | ADD TASK Gọi thợ sửa máy lạnh / 28/12 09:00 / nhắc lúc 07:00
            thêm việc nộp hồ sơ 5/1, nhắc trước 1 ngày | ADD TASK Nộp hồ sơ / 05/01 / nhắc P1D
            thêm việc nộp hồ sơ 5/1, nhắc trước 1 tiếng rưỡi | ADD TASK Nộp hồ sơ / 05/01 / nhắc PT1H30M
            thêm việc nộp hồ sơ 5/1, dặn mang bản gốc, nhắc trước nửa tiếng | ADD TASK Nộp hồ sơ / 05/01 / nhắc PT30M / dặn mang bản gốc
            thêm việc mua quà 5/1, dặn hỏi mẹ thích gì không | ADD TASK Mua quà / 05/01 / dặn hỏi mẹ thích gì không
            dời họp nhóm sang 17h | MOVE ANY họp nhóm / 17:00
            doi hop nhom sang 17h | MOVE ANY hop nhom / 17:00
            dời lịch họp nhóm thứ Ba sang thứ Tư 17h đến 18h | MOVE EVENT họp nhóm [29/12] / 30/12 17:00-18:00
            đổi lịch họp nhóm từ thứ Ba sang thứ Tư | MOVE EVENT họp nhóm [29/12] / 30/12
            gia hạn nộp báo cáo đến 5/1 | MOVE TASK nộp báo cáo / 05/01
            dời cuộc họp nhóm sang 17h | MOVE EVENT họp nhóm / 17:00
            bạn có thể dời họp nhóm sang 17h được không | MOVE ANY họp nhóm / 17:00
            dời họp nhóm từ 15h sang 17h | MOVE ANY họp nhóm [15:00] / 17:00
            đổi giờ họp nhóm thành 9h30 | MOVE ANY họp nhóm / 09:30
            đổi hạn nộp báo cáo sang thứ Hai | MOVE TASK nộp báo cáo / 28/12
            lùi hạn việc nộp báo cáo đến 5/1 | MOVE TASK nộp báo cáo / 05/01
            dời họp nhóm 17h mai | MOVE ANY họp nhóm / 28/12 17:00
            dời họp nhóm sang 17h, nhắc trước 1 giờ | MOVE ANY họp nhóm / 17:00 / nhắc PT1H
            dặn họp nhóm: mang thêm sạc | NOTE ANY họp nhóm / dặn mang thêm sạc
            dặn lịch họp nhóm thứ Ba: tới lúc 14:45, gửi xe tầng 2 | NOTE EVENT họp nhóm [29/12] / dặn tới lúc 14:45, gửi xe tầng 2
            dặn họp nhóm: mang sạc, nhắc trước 30 phút | NOTE ANY họp nhóm / nhắc PT30M / dặn mang sạc
            ghi chú cho việc nộp hồ sơ: hỏi lại cô Hạnh? | NOTE TASK nộp hồ sơ / dặn hỏi lại cô Hạnh?
            """)
    void aRequestIsReadAsTheOwnerMeantIt(String message, String expected) {
        assertThat(ChangeRequest.of(message, TODAY).map(ChangeRequestTest::describe)).contains(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            thêm lịch | Cậu muốn thêm lịch gì?
            thêm việc | Cậu muốn thêm việc gì?
            thêm lịch họp nhóm 3h mai | 3h sáng hay 15h?
            thêm lịch họp nhóm 12h đêm mai | Tôi không chắc
            thêm lịch họp nhóm 25h mai | Tôi không đọc được giờ
            thêm lịch họp nhóm 9h hay 10h mai | nhiều giờ quá
            thêm lịch họp nhóm 9h mai rồi 5/1 | nhiều ngày quá
            thêm lịch họp nhóm 9h tuần sau | là ngày nào?
            thêm lịch họp nhóm cả ngày mai lúc 9h | Cả ngày hay lúc 09:00?
            thêm lịch họp nhóm 9h mai, nhắc nhé | Cậu muốn tôi nhắc lúc nào?
            dời họp nhóm | Cậu muốn dời sang lúc nào?
            dời sang 17h | Mục nào thưa cậu?
            thêm lịch họp 15h mai, nhắc trước 1 ngày, nhắc trước 30 phút | Mỗi câu tôi đặt được một giờ nhắc
            dặn họp nhóm mang thêm sạc | dấu hai chấm
            xóa lịch họp nhóm | Xóa hay hủy thì tôi chưa làm
            xong việc nộp báo cáo | Đánh dấu xong thì tôi chưa làm
            nhắc tôi 9h mai gọi cho mẹ | tôi chưa ghi gì
            """)
    void whatIsMissingOrUnclearIsAskedBack(String message, String expected) {
        assertThat(catchThrowable(() -> ChangeRequest.of(message, TODAY)))
                .as(message).isInstanceOf(Unclear.class).hasMessageContaining(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "mai có lịch gì", "lịch họp nhóm mấy giờ", "thêm lịch kiểu gì", "đổi lịch ở đâu", "cô Hạnh dặn gì",
        "việc nào đang trễ", "ghi chú của cô Hạnh ở đâu?", "chuyển khoản tiền nhà", "đặt vé xe tết chưa",
        "sửa xe hết bao nhiêu tiền", "tuần này dời mấy việc rồi", "có việc nào hạn thứ Sáu không",
        "hủy lịch họp nhóm chưa", "cho tôi xem lịch tuần này", "nhắc tôi các việc tuần này", "nhắc lại cô Hạnh dặn gì", "dặn cô Hạnh thế nào rồi",
        "dịch bài báo sang tiếng Anh", ""})
    void aQuestionIsLeftToTheAi(String message) {
        assertThat(ChangeRequest.of(message, TODAY)).isEmpty();
    }

    /**
     * Khong mot cau nao cua thuc nghiem khoa luan bi doc thanh cau nho ghi so, nen so lieu da do o Chuong 5 van dung.
     * Chi doc cac file cau hoi: results/ va lab/ co ca cau tra loi cua AI va doan du lieu, khong ai nhan nhung chu do cho
     * bot. Khong in cau, chi in vi tri. Bo qua khi thu muc experiment/ khong co (vi du build trong image).
     */
    @Test
    void noExperimentQuestionIsMistakenForAChange() throws IOException {
        Path root = Path.of("../experiment");
        assumeTrue(Files.exists(root));
        List<Path> files = new ArrayList<>(List.of(root.resolve("reader.json")));
        for (String folder : List.of("questions", "asks")) {
            try (Stream<Path> inside = Files.list(root.resolve(folder))) {
                inside.filter(path -> path.toString().endsWith(".json")).sorted().forEach(files::add);
            }
        }
        List<String> asked = new ArrayList<>();
        for (Path file : files) {
            for (String key : List.of("text", "plain", "question", "ask", "q")) {
                List<Object> found = JsonPath.read(Files.readString(file), "$.." + key);
                found.stream().filter(String.class::isInstance).map(String.class::cast).forEach(asked::add);
            }
        }

        assertThat(asked).hasSizeGreaterThan(200);
        for (int i = 0; i < asked.size(); i++) {
            assertThat(ChangeRequest.of(asked.get(i), TODAY).isPresent()).as("cau thu %d", i).isFalse();
        }
    }

    /** "Sửa", "đổi", "chuyển" khong chac la doi lich: ngay gio mo ho thi chi ghi lai cau hoi, con hoi hay khong tuy so. */
    @Test
    void anUnclearTimeInADoubtfulSentenceIsNotAskedBackStraightAway() {
        ChangeRequest moved = ChangeRequest.of("chuyển họp nhóm thứ Ba sang 3h", TODAY).orElseThrow();
        assertThat(describe(moved)).isEqualTo("MOVE ANY họp nhóm [29/12] / -");
        assertThat(moved.unclear()).contains("3h sáng hay 15h?");
        assertThat(moved.sure()).isFalse();

        assertThat(ChangeRequest.of("Sửa lỗi xuất file Excel. Ngày bị đổi thành tháng trước ngày sau.", TODAY))
                .hasValueSatisfying(request -> assertThat(request.unclear()).isNotNull());
        assertThat(ChangeRequest.of("sửa xe 3h hay 5h", TODAY)).isEmpty();
        assertThat(ChangeRequest.of("dời họp nhóm sang 17h", TODAY).orElseThrow().unclear()).isNull();
    }

    /** Bot tra loi tren mot luong: mot tin dai va ky cuc khong duoc lam bot dung im. */
    @Test
    void aLongOddMessageIsReadQuickly() {
        String odd = "thêm lịch " + "mai ".repeat(120);

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> assertThat(catchThrowable(
                () -> ChangeRequest.of(odd, TODAY))).isInstanceOf(Unclear.class));
    }

    private static String describe(ChangeRequest request) {
        List<String> parts = new ArrayList<>();
        String filter = describe(request.filter());
        parts.add(request.kind() + " " + request.target() + " " + request.name()
                + (filter.equals("-") ? "" : " [" + filter + "]"));
        if (request.kind() != ChangeRequest.Kind.NOTE) {
            parts.add(describe(request.when()));
        }
        if (request.reminder() != null) {
            parts.add(request.reminder().before() != null
                    ? "nhắc " + request.reminder().before()
                    : "nhắc lúc " + describe(request.reminder().at()));
        }
        if (request.note() != null) {
            parts.add("dặn " + request.note());
        }
        if (request.repeated()) {
            parts.add("lặp lại");
        }
        return String.join(" / ", parts);
    }

    private static String describe(When when) {
        List<String> parts = new ArrayList<>();
        if (when.from() != null) {
            parts.add(day(when.from()) + (when.manyDays() ? ".." + day(when.to()) : ""));
        }
        if (when.start() != null) {
            parts.add(when.start() + (when.end() == null ? "" : "-" + when.end()));
        }
        if (when.allDay()) {
            parts.add("cả ngày");
        }
        return parts.isEmpty() ? "-" : String.join(" ", parts);
    }

    private static String day(LocalDate date) {
        return "%02d/%02d".formatted(date.getDayOfMonth(), date.getMonthValue());
    }
}
