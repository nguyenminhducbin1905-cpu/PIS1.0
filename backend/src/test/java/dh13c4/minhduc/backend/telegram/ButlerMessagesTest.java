package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.TodaySamples.TODAY;
import static dh13c4.minhduc.backend.telegram.TodaySamples.allDay;
import static dh13c4.minhduc.backend.telegram.TodaySamples.atTime;
import static dh13c4.minhduc.backend.telegram.TodaySamples.due;
import static dh13c4.minhduc.backend.telegram.TodaySamples.high;
import static dh13c4.minhduc.backend.telegram.TodaySamples.late;
import static dh13c4.minhduc.backend.telegram.TodaySamples.page;
import static dh13c4.minhduc.backend.telegram.TodaySamples.task;
import static dh13c4.minhduc.backend.telegram.TodaySamples.timed;
import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.AgendaTaskResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayEventResponse;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Loi quan gia (SRS QG1, QG3, QG4): so khop tung chu, vi giong noi la phan chu nghe thay moi ngay. */
class ButlerMessagesTest {

    private static final AgendaDayResponse FREE_DAY = tomorrow(List.of(), 0);
    private static final TodayResponse FREE = page(List.of(), List.of(), List.of(), List.of());

    private static final TodayResponse BUSY = page(
            List.of(
                    event(timed(1, "Học Java", "08:00", "10:00", false, false)),
                    event(timed(2, "Xem phim", "20:30", "22:00", false, false))),
            List.of(late(task("Nộp CV", TaskStatus.TODO, 0), TODAY.minusDays(2), "07:00"),
                    late(task("Gửi đơn", TaskStatus.TODO, 0), TODAY.minusDays(1), "18:00")),
            List.of(due(task("Viết tổng kết", TaskStatus.TODO, 0), TODAY, "23:59", null)),
            List.of(new TodayTaskResponse(
                    task("Vẽ poster", TaskStatus.IN_PROGRESS, 10), null, null, null, null, null, false)));

    private static String reply(SmallTalk talk, TodayResponse page) {
        return ButlerMessages.reply(talk, page, FREE_DAY, 0);
    }

    @Test
    void aGreetingComesWithWhatMattersNow() {
        assertThat(reply(SmallTalk.GREETING, BUSY)).isEqualTo("""
                Chào buổi tối, cậu chủ.
                Hôm nay cậu còn 1 việc: Viết tổng kết, hạn 23:59.
                Tiếp theo cậu có Xem phim lúc 20:30.
                Có 2 việc đang trễ, khi nào rảnh cậu xem /tre.""");
        assertThat(reply(SmallTalk.GREETING, FREE))
                .isEqualTo("Chào buổi tối, cậu chủ.\nHôm nay cậu không còn việc nào đến hạn.");
    }

    @Test
    void theGreetingFollowsTheClock() {
        assertThat(greetingAt("04:00")).startsWith("Chào buổi sáng, cậu chủ.\n");
        assertThat(greetingAt("10:59")).startsWith("Chào buổi sáng, cậu chủ.\n");
        assertThat(greetingAt("11:00")).startsWith("Chào buổi trưa, cậu chủ.\n");
        assertThat(greetingAt("13:00")).startsWith("Chào buổi chiều, cậu chủ.\n");
        assertThat(greetingAt("18:00")).startsWith("Chào buổi tối, cậu chủ.\n");
        assertThat(greetingAt("22:59")).startsWith("Chào buổi tối, cậu chủ.\n");
        assertThat(greetingAt("23:00")).startsWith("Khuya rồi, cậu chủ.\n");
        assertThat(greetingAt("03:59")).startsWith("Khuya rồi, cậu chủ.\n");
    }

    @Test
    void severalTasksNameTheNearestOneEvenInsideAnEvent() {
        TodayResponse page = page(
                List.of(new TodayEventResponse(
                        timed(1, "Họp nhóm", "19:30", "21:00", false, false),
                        due(high("Chuẩn bị slide"), TODAY, "19:30", null),
                        null,
                        null)),
                List.of(),
                List.of(due(task("Viết tổng kết", TaskStatus.TODO, 0), TODAY, "23:59", null)),
                List.of());

        assertThat(reply(SmallTalk.GREETING, page)).isEqualTo("""
                Chào buổi tối, cậu chủ.
                Hôm nay cậu còn 2 việc, gần nhất là Chuẩn bị slide, hạn 19:30.
                Tiếp theo cậu có Họp nhóm lúc 19:30.""");
    }

    @Test
    void goodNightTellsTheFirstThingOfTheNextDay() {
        assertThat(goodNight("22:00", tomorrow(List.of(allDay(1, "Vy lên chơi"),
                        timed(2, "Trực đêm", null, "02:00", true, false),
                        timed(3, "Ca thực tập", "08:30", "17:30", false, false)), 2)))
                .isEqualTo("Chúc cậu ngủ ngon.\nSáng mai cậu có Ca thực tập lúc 08:30.");
        assertThat(goodNight("22:00", tomorrow(List.of(timed(1, "Đá bóng", "17:00", "19:00", false, false)), 0)))
                .isEqualTo("Chúc cậu ngủ ngon.\nChiều mai cậu có Đá bóng lúc 17:00.");
        assertThat(goodNight("22:00", tomorrow(List.of(timed(1, "Ra sân bay", "02:30", "04:00", false, false)), 0)))
                .isEqualTo("Chúc cậu ngủ ngon.\nRạng sáng mai cậu có Ra sân bay lúc 02:30.");
        assertThat(goodNight("22:00", tomorrow(List.of(allDay(1, "Vy lên chơi")), 2)))
                .isEqualTo("Chúc cậu ngủ ngon.\nMai cả ngày cậu có Vy lên chơi.");
        assertThat(goodNight("22:00", tomorrow(List.of(), 2)))
                .isEqualTo("Chúc cậu ngủ ngon.\nMai cậu có 2 việc đến hạn.");
        assertThat(goodNight("22:00", FREE_DAY))
                .isEqualTo("Chúc cậu ngủ ngon.\nMai lịch trống, cậu cứ ngủ thêm một chút.");
    }

    @Test
    void afterMidnightTheNextDayIsToday() {
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "23:59"))).isEqualTo(TODAY.plusDays(1));
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "00:00"))).isEqualTo(TODAY);
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "03:59"))).isEqualTo(TODAY);
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "04:00"))).isEqualTo(TODAY.plusDays(1));

        AgendaDayResponse today = new AgendaDayResponse(
                TODAY, List.of(timed(1, "Ca thực tập", "08:30", "17:30", false, false)), List.of());

        assertThat(goodNight("00:30", today)).isEqualTo("Chúc cậu ngủ ngon.\nSáng nay cậu có Ca thực tập lúc 08:30.");
        assertThat(goodNight("00:30", new AgendaDayResponse(TODAY, List.of(), List.of())))
                .isEqualTo("Chúc cậu ngủ ngon.\nHôm nay lịch trống, cậu cứ ngủ thêm một chút.");
    }

    @Test
    void otherSmallTalk() {
        assertThat(reply(SmallTalk.HOW_ARE_YOU, BUSY)).isEqualTo("Tôi vẫn khỏe, cảm ơn cậu đã hỏi.\n"
                + "Chỉ có sổ việc là hơi mệt: 2 việc đang trễ, khi nào rảnh cậu xem /tre.");
        assertThat(reply(SmallTalk.HOW_ARE_YOU, FREE)).isEqualTo(
                "Tôi vẫn khỏe, cảm ơn cậu đã hỏi.\nSổ không có việc nào trễ nên tôi khá thong thả.");
        assertThat(reply(SmallTalk.TIRED, BUSY)).isEqualTo("""
                Cậu nghỉ một lát đi, sổ việc để tôi trông.
                Hôm nay cậu còn 1 việc: Viết tổng kết, hạn 23:59.""");
        assertThat(reply(SmallTalk.TIME, atTime(BUSY, "07:05")))
                .isEqualTo("Bây giờ là 07:05, Thứ Tư, 23/12/2026, thưa cậu.");
        assertThat(reply(SmallTalk.WISHES, FREE)).isEqualTo("Cảm ơn cậu chủ, chúc cậu cũng vậy.");
        assertThat(reply(SmallTalk.GOODBYE, FREE)).isEqualTo("Cậu đi cẩn thận. Việc nào sắp đến hạn tôi sẽ nhắn.");
        assertThat(reply(SmallTalk.DONE, BUSY)).isEqualTo("Cậu làm tốt lắm. "
                + "Đánh dấu xong thì tôi chưa làm qua tin nhắn được, cậu bấm ở trang Hôm nay giúp tôi.");
        assertThat(reply(SmallTalk.INTRODUCE, FREE)).isEqualTo("""
                Tôi là PIS, quản gia mạng của cậu chủ. Tôi giữ lịch và sổ việc, việc nào sắp đến hạn tôi nhắc trước \
                1 giờ. Cậu nhờ tôi thêm lịch, thêm việc, dời giờ hay ghi lời dặn cũng được, buồn chán thì cứ nói \
                chuyện với tôi. \
                Cậu cứ hỏi tôi bằng câu bình thường, hoặc gọi:
                /homnay: Sự kiện và việc của hôm nay
                /tre: Việc quá hạn
                /tuan: Sự kiện và việc có hạn trong 7 ngày tới""");
        assertThat(ButlerMessages.notUnderstood()).isEqualTo("""
                Thưa cậu, câu này tôi chưa hiểu. Cậu cứ hỏi tôi bằng câu bình thường, hoặc gọi:
                /homnay: Sự kiện và việc của hôm nay
                /tre: Việc quá hạn
                /tuan: Sự kiện và việc có hạn trong 7 ngày tới""");
    }

    /** Hoi ve chinh PIS (QG2): luon noi ro minh la may, va khong tu nhan la biet dieu gi ve chu. */
    @Test
    void itKnowsWhoItIs() {
        assertThat(List.of(reply(SmallTalk.WHO, atTime(FREE, "19:04")), reply(SmallTalk.WHO, atTime(FREE, "19:05"))))
                .doesNotHaveDuplicates()
                .allSatisfy(text -> assertThat(text).startsWith("Tôi là PIS, ").contains("quản gia mạng của cậu chủ"));
        assertThat(reply(SmallTalk.MACHINE, FREE)).startsWith("Tôi là chương trình máy tính, không phải người");
        assertThat(reply(SmallTalk.NOT_ANOTHER_AI, FREE)).startsWith("Tôi là PIS, chạy trên máy ở nhà cậu");
        assertThat(reply(SmallTalk.MAKER, FREE)).contains("cậu chủ viết ra tôi");
        assertThat(reply(SmallTalk.ABOUT_OWNER, BUSY)).startsWith("Tôi chỉ biết những gì cậu ghi trong sổ");
    }

    /** Duong day phai go dung tung so: sai mot so la chu goi vao cho khac. */
    @Test
    void someoneInDangerIsSentToPeopleWhoCanHelp() {
        assertThat(reply(SmallTalk.IN_DANGER, BUSY)).contains("096 306 1414", "115", "một người cậu tin")
                .doesNotContain("\n");
    }

    @Test
    void jokesAndRiddlesAreToldInTurn() {
        List<String> jokes = IntStream.range(0, 10).mapToObj(told -> told(SmallTalk.JOKE, told)).toList();
        List<String> riddles = IntStream.range(0, 6).mapToObj(told -> told(SmallTalk.RIDDLE, told)).toList();

        assertThat(jokes).doesNotHaveDuplicates();
        assertThat(riddles).doesNotHaveDuplicates().allSatisfy(riddle -> assertThat(riddle).startsWith("Đố cậu, "));
        assertThat(told(SmallTalk.JOKE, 10)).isEqualTo(jokes.getFirst());
        assertThat(told(SmallTalk.JOKE, -1)).as("so dem co the am").isEqualTo(jokes.getLast());
    }

    /**
     * RecentTalk chi nho dong dau de dua cho 4B (QG7), nen dong dau cua moi cau dap phai nhu nhau du so day hay trong.
     */
    @ParameterizedTest
    @EnumSource(SmallTalk.class)
    void theFirstLineNeverHoldsAnythingFromTheBook(SmallTalk talk) {
        AgendaDayResponse busyDay = tomorrow(List.of(timed(3, "Ca thực tập", "08:30", "17:30", false, false)), 2);

        assertThat(ButlerMessages.reply(talk, BUSY, busyDay, 0).lines().findFirst())
                .isEqualTo(ButlerMessages.reply(talk, FREE, FREE_DAY, 0).lines().findFirst())
                .hasValueSatisfying(line -> assertThat(line).isNotBlank());
    }

    @Test
    void thanksDoNotAlwaysGetTheSameAnswer() {
        assertThat(List.of(thanksAt("19:03"), thanksAt("19:04"), thanksAt("19:05"))).doesNotHaveDuplicates()
                .contains("Đó là việc của tôi, thưa cậu.");
        assertThat(reply(SmallTalk.PRAISE, atTime(FREE, "19:04"))).isNotEqualTo(reply(SmallTalk.PRAISE, FREE));
        assertThat(reply(SmallTalk.ACKNOWLEDGE, atTime(FREE, "19:04"))).isEqualTo("Vâng, thưa cậu.");
    }

    @Test
    void theMorningMessageListsTheDay() {
        assertThat(ButlerMessages.morning(atTime(BUSY, "07:00"), false)).isEqualTo("""
                Chào buổi sáng, cậu chủ. Hôm nay là Thứ Tư, 23/12/2026.

                Sự kiện hôm nay: 2
                • 08:00–10:00: Học Java
                • 20:30–22:00: Xem phim

                Đến hạn hôm nay: 1
                • Viết tổng kết (hạn 23:59)

                Đang làm: 1
                • Vẽ poster (đang làm 10%)

                Có 2 việc đang trễ, khi nào rảnh cậu xem /tre.
                Chúc cậu một ngày suôn sẻ.""");
    }

    @Test
    void anEmptyOrLateMorningSaysSo() {
        assertThat(ButlerMessages.morning(FREE, true)).isEqualTo("""
                Chào buổi sáng, cậu chủ. Hôm nay là Thứ Tư, 23/12/2026. Tôi báo hơi muộn, cậu thông cảm.

                Hôm nay lịch trống và không có việc nào đến hạn.

                Chúc cậu một ngày suôn sẻ.""");
    }

    private static String told(SmallTalk talk, int told) {
        return ButlerMessages.reply(talk, FREE, FREE_DAY, told);
    }

    private static String greetingAt(String time) {
        return reply(SmallTalk.GREETING, atTime(FREE, time));
    }

    private static String thanksAt(String time) {
        return reply(SmallTalk.THANKS, atTime(FREE, time));
    }

    private static String goodNight(String time, AgendaDayResponse nextDay) {
        return ButlerMessages.reply(SmallTalk.GOOD_NIGHT, atTime(BUSY, time), nextDay, 0);
    }

    private static TodayEventResponse event(AgendaItemResponse item) {
        return new TodayEventResponse(item, null, null, null);
    }

    private static AgendaDayResponse tomorrow(List<AgendaItemResponse> items, int dueTasks) {
        AgendaTaskResponse dueTask = new AgendaTaskResponse(
                due(task("Việc mai", TaskStatus.TODO, 0), TODAY.plusDays(1), "23:59", null), null);
        return new AgendaDayResponse(TODAY.plusDays(1), items, Collections.nCopies(dueTasks, dueTask));
    }
}
