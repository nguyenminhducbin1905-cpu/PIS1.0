package dh13c4.minhduc.backend.telegram;

import static dh13c4.minhduc.backend.telegram.TodaySamples.TODAY;
import static dh13c4.minhduc.backend.telegram.TodaySamples.agenda;
import static dh13c4.minhduc.backend.telegram.TodaySamples.allDay;
import static dh13c4.minhduc.backend.telegram.TodaySamples.due;
import static dh13c4.minhduc.backend.telegram.TodaySamples.high;
import static dh13c4.minhduc.backend.telegram.TodaySamples.late;
import static dh13c4.minhduc.backend.telegram.TodaySamples.page;
import static dh13c4.minhduc.backend.telegram.TodaySamples.task;
import static dh13c4.minhduc.backend.telegram.TodaySamples.timed;
import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.event.AgendaTaskResponse;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayEventResponse;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Chu cua cac tin tra loi (SRS TG5): so khop tung chu, vi day la thu chu doc tren dien thoai. */
class TelegramMessagesTest {

    @Test
    void todayShowsEventsDueTasksAndWorkInProgress() {
        TodayResponse page = page(
                List.of(
                        new TodayEventResponse(allDay(1, "Sinh nhật Lan"), null, null, null),
                        new TodayEventResponse(
                                timed(2, "Họp nhóm", "09:00", "11:00", false, false),
                                late(task("Chuẩn bị slide", TaskStatus.IN_PROGRESS, 40), TODAY.minusDays(1), "23:59"),
                                null,
                                null),
                        new TodayEventResponse(
                                timed(3, "Xem phim", "20:00", null, false, false), null, "Mua vé", TaskStatus.DONE)),
                List.of(late(task("Nộp CV", TaskStatus.TODO, 0), TODAY.minusDays(2), "07:00")),
                List.of(
                        due(high("Nộp bài Java"), TODAY, "20:00", null),
                        due(task("Đọc 20 trang", TaskStatus.TODO, 0), TODAY, "23:59", "Ôn TOEIC")),
                List.of(
                        new TodayTaskResponse(
                                task("Vẽ poster", TaskStatus.IN_PROGRESS, 10), null, null, null, null, null, false),
                        due(task("Viết chương 2", TaskStatus.IN_PROGRESS, 55), LocalDate.of(2027, 1, 15), "23:59",
                                null)));

        assertThat(TelegramMessages.today(page)).isEqualTo("""
                Hôm nay: Thứ Tư, 23/12/2026, 19:05

                Sự kiện hôm nay: 3
                • Cả ngày: Sinh nhật Lan
                • 09:00–11:00: Họp nhóm
                   Task quá hạn: Chuẩn bị slide (hạn 22/12/2026 23:59, đang làm 40%)
                • 20:00 → hết ngày: Xem phim
                   Task: Mua vé (xong)

                Đến hạn hôm nay: 2
                • Nộp bài Java (hạn 20:00, ưu tiên cao)
                • Đọc 20 trang (hạn 23:59, thuộc "Ôn TOEIC")

                Đang làm: 2
                • Vẽ poster (đang làm 10%)
                • Viết chương 2 (hạn 15/01/2027 23:59, đang làm 55%)

                Quá hạn: 2, xem /tre
                Xong trong 7 ngày: 12
                7 ngày tới: xem /tuan""");
    }

    @Test
    void anEmptyDayStillShowsEveryCount() {
        assertThat(TelegramMessages.today(page(List.of(), List.of(), List.of(), List.of()))).isEqualTo("""
                Hôm nay: Thứ Tư, 23/12/2026, 19:05

                Sự kiện hôm nay: 0

                Đến hạn hôm nay: 0

                Đang làm: 0

                Quá hạn: 0, xem /tre
                Xong trong 7 ngày: 12
                7 ngày tới: xem /tuan""");
    }

    @Test
    void overdueListsEveryTaskWithItsDate() {
        TaskResponse blocked = task("Gửi đơn", TaskStatus.TODO, 0, Priority.LOW, "Xin chữ ký");
        TodayResponse page = page(
                List.of(),
                List.of(late(task("Nộp CV", TaskStatus.TODO, 0), TODAY.minusDays(2), "07:00"),
                        late(blocked, TODAY, "18:00")),
                List.of(),
                List.of());

        assertThat(TelegramMessages.overdue(page)).isEqualTo("""
                Quá hạn: 2 việc, tính đến 19:05 Thứ Tư, 23/12/2026
                • Nộp CV (hạn 21/12/2026 07:00)
                • Gửi đơn (hạn 23/12/2026 18:00, bị chặn bởi "Xin chữ ký")""");
        assertThat(TelegramMessages.overdue(page(List.of(), List.of(), List.of(), List.of())))
                .isEqualTo("Quá hạn: 0 việc, tính đến 19:05 Thứ Tư, 23/12/2026");
    }

    @Test
    void nextDaysGroupsEventsAndDueTasksByDayAndSkipsEmptyDays() {
        AgendaResponse agenda = agenda(
                new AgendaDayResponse(
                        LocalDate.of(2026, 12, 24),
                        List.of(timed(1, "Trực đêm", null, "02:00", true, false),
                                timed(2, "Thi Java", "08:00", "10:00", false, false)),
                        List.of(new AgendaTaskResponse(due(high("Ôn thi"), TODAY.plusDays(1), "08:00", null), 2L),
                                new AgendaTaskResponse(
                                        due(task("Nộp báo cáo", TaskStatus.TODO, 0), TODAY.plusDays(1), "23:59", null),
                                        null))),
                new AgendaDayResponse(LocalDate.of(2026, 12, 25), List.of(), List.of()),
                new AgendaDayResponse(
                        LocalDate.of(2026, 12, 27),
                        List.of(timed(3, "Đi Đà Lạt", "22:00", null, false, true),
                                timed(4, "Gọi mẹ", "09:00", "09:00", false, false)),
                        List.of()));

        assertThat(TelegramMessages.nextDays(agenda)).isEqualTo("""
                7 ngày tới: 24/12/2026 đến 30/12/2026

                Thứ Năm, 24/12/2026
                • hôm trước → 02:00: Trực đêm
                • 08:00–10:00: Thi Java
                   Task: Ôn thi (hạn 08:00, ưu tiên cao)
                • Nộp báo cáo (hạn 23:59)

                Chủ nhật, 27/12/2026
                • 22:00 → hôm sau: Đi Đà Lạt
                • 09:00: Gọi mẹ""");
    }

    @Test
    void anEmptyWeekSaysSo() {
        assertThat(TelegramMessages.nextDays(
                        agenda(new AgendaDayResponse(LocalDate.of(2026, 12, 24), List.of(), List.of()))))
                .isEqualTo("7 ngày tới: 24/12/2026 đến 30/12/2026\nKhông có sự kiện hay việc có hạn.");
    }

    @Test
    void descriptionsAndPlacesNeverGoThroughTelegram() {
        TodayResponse page = page(
                List.of(new TodayEventResponse(allDay(1, "Khám răng"), null, null, null)),
                List.of(),
                List.of(due(task("Nộp CV", TaskStatus.TODO, 0), TODAY, "23:59", null)),
                List.of());

        assertThat(TelegramMessages.today(page)).doesNotContain("MO TA RIENG").doesNotContain("DIA DIEM RIENG");
    }

    @Test
    void aTaskHiddenInsideATodayEventStillCountsAsOverdue() {
        TodayResponse page = page(
                List.of(new TodayEventResponse(
                        timed(1, "Họp nhóm", "09:00", "11:00", false, false),
                        late(task("Chuẩn bị slide", TaskStatus.TODO, 0), TODAY.minusDays(3), "08:00"),
                        null,
                        null)),
                List.of(late(task("Nộp CV", TaskStatus.TODO, 0), TODAY.minusDays(2), "07:00")),
                List.of(),
                List.of());

        assertThat(TelegramMessages.overdue(page)).isEqualTo("""
                Quá hạn: 2 việc, tính đến 19:05 Thứ Tư, 23/12/2026
                • Chuẩn bị slide (hạn 20/12/2026 08:00)
                • Nộp CV (hạn 21/12/2026 07:00)""");
        assertThat(TelegramMessages.today(page)).contains("\nQuá hạn: 2, xem /tre\n");
    }
}
