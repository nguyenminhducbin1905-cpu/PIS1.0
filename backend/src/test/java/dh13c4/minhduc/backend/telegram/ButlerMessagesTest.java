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
import org.junit.jupiter.api.Test;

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
        return ButlerMessages.reply(talk, page, FREE_DAY);
    }

    @Test
    void aGreetingComesWithWhatMattersNow() {
        assertThat(reply(SmallTalk.GREETING, BUSY)).isEqualTo("""
                Chào buổi tối, cậu chủ. Hôm nay cậu còn 1 việc: Viết tổng kết, hạn 23:59.
                Tiếp theo cậu có Xem phim lúc 20:30.
                Có 2 việc đang trễ, khi nào rảnh cậu xem /tre.""");
        assertThat(reply(SmallTalk.GREETING, FREE))
                .isEqualTo("Chào buổi tối, cậu chủ. Hôm nay cậu không còn việc nào đến hạn.");
    }

    @Test
    void theGreetingFollowsTheClock() {
        assertThat(greetingAt("04:00")).startsWith("Chào buổi sáng, cậu chủ. ");
        assertThat(greetingAt("10:59")).startsWith("Chào buổi sáng, cậu chủ. ");
        assertThat(greetingAt("11:00")).startsWith("Chào buổi trưa, cậu chủ. ");
        assertThat(greetingAt("13:00")).startsWith("Chào buổi chiều, cậu chủ. ");
        assertThat(greetingAt("18:00")).startsWith("Chào buổi tối, cậu chủ. ");
        assertThat(greetingAt("22:59")).startsWith("Chào buổi tối, cậu chủ. ");
        assertThat(greetingAt("23:00")).startsWith("Khuya rồi, cậu chủ. ");
        assertThat(greetingAt("03:59")).startsWith("Khuya rồi, cậu chủ. ");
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
                Chào buổi tối, cậu chủ. Hôm nay cậu còn 2 việc, gần nhất là Chuẩn bị slide, hạn 19:30.
                Tiếp theo cậu có Họp nhóm lúc 19:30.""");
    }

    @Test
    void goodNightTellsTheFirstThingOfTheNextDay() {
        assertThat(goodNight("22:00", tomorrow(List.of(allDay(1, "Vy lên chơi"),
                        timed(2, "Trực đêm", null, "02:00", true, false),
                        timed(3, "Ca thực tập", "08:30", "17:30", false, false)), 2)))
                .isEqualTo("Chúc cậu ngủ ngon. Sáng mai cậu có Ca thực tập lúc 08:30.");
        assertThat(goodNight("22:00", tomorrow(List.of(timed(1, "Đá bóng", "17:00", "19:00", false, false)), 0)))
                .isEqualTo("Chúc cậu ngủ ngon. Chiều mai cậu có Đá bóng lúc 17:00.");
        assertThat(goodNight("22:00", tomorrow(List.of(timed(1, "Ra sân bay", "02:30", "04:00", false, false)), 0)))
                .isEqualTo("Chúc cậu ngủ ngon. Rạng sáng mai cậu có Ra sân bay lúc 02:30.");
        assertThat(goodNight("22:00", tomorrow(List.of(allDay(1, "Vy lên chơi")), 2)))
                .isEqualTo("Chúc cậu ngủ ngon. Mai cả ngày cậu có Vy lên chơi.");
        assertThat(goodNight("22:00", tomorrow(List.of(), 2)))
                .isEqualTo("Chúc cậu ngủ ngon. Mai cậu có 2 việc đến hạn.");
        assertThat(goodNight("22:00", FREE_DAY))
                .isEqualTo("Chúc cậu ngủ ngon. Mai lịch trống, cậu cứ ngủ thêm một chút.");
    }

    @Test
    void afterMidnightTheNextDayIsToday() {
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "23:59"))).isEqualTo(TODAY.plusDays(1));
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "00:00"))).isEqualTo(TODAY);
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "03:59"))).isEqualTo(TODAY);
        assertThat(ButlerMessages.nextMorning(atTime(FREE, "04:00"))).isEqualTo(TODAY.plusDays(1));

        AgendaDayResponse today = new AgendaDayResponse(
                TODAY, List.of(timed(1, "Ca thực tập", "08:30", "17:30", false, false)), List.of());

        assertThat(goodNight("00:30", today)).isEqualTo("Chúc cậu ngủ ngon. Sáng nay cậu có Ca thực tập lúc 08:30.");
        assertThat(goodNight("00:30", new AgendaDayResponse(TODAY, List.of(), List.of())))
                .isEqualTo("Chúc cậu ngủ ngon. Hôm nay lịch trống, cậu cứ ngủ thêm một chút.");
    }

    @Test
    void otherSmallTalk() {
        assertThat(reply(SmallTalk.HOW_ARE_YOU, BUSY)).isEqualTo("Tôi vẫn khỏe, cảm ơn cậu đã hỏi. "
                + "Chỉ có sổ việc là hơi mệt: 2 việc đang trễ, khi nào rảnh cậu xem /tre.");
        assertThat(reply(SmallTalk.HOW_ARE_YOU, FREE)).isEqualTo(
                "Tôi vẫn khỏe, cảm ơn cậu đã hỏi. Sổ không có việc nào trễ nên tôi khá thong thả.");
        assertThat(reply(SmallTalk.TIRED, BUSY)).isEqualTo("""
                Cậu nghỉ một lát đi, sổ việc để tôi trông.
                Hôm nay cậu còn 1 việc: Viết tổng kết, hạn 23:59.""");
        assertThat(reply(SmallTalk.WISHES, FREE)).isEqualTo("Cảm ơn cậu chủ, chúc cậu cũng vậy.");
        assertThat(reply(SmallTalk.GOODBYE, FREE)).isEqualTo("Cậu đi cẩn thận. Việc nào sắp đến hạn tôi sẽ nhắn.");
        assertThat(reply(SmallTalk.DONE, BUSY)).isEqualTo("Cậu làm tốt lắm. "
                + "Đánh dấu xong thì tôi chưa làm qua tin nhắn được, cậu bấm ở trang Hôm nay giúp tôi.");
        assertThat(reply(SmallTalk.INTRODUCE, FREE)).isEqualTo("""
                Tôi là PIS, quản gia của cậu. Tôi giữ lịch và sổ việc, việc nào sắp đến hạn tôi nhắc trước 1 giờ. \
                Cậu nhờ tôi thêm lịch, thêm việc, dời giờ hay ghi lời dặn cũng được. \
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

    private static String greetingAt(String time) {
        return reply(SmallTalk.GREETING, atTime(FREE, time));
    }

    private static String thanksAt(String time) {
        return reply(SmallTalk.THANKS, atTime(FREE, time));
    }

    private static String goodNight(String time, AgendaDayResponse nextDay) {
        return ButlerMessages.reply(SmallTalk.GOOD_NIGHT, atTime(BUSY, time), nextDay);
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
