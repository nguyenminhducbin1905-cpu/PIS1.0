package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import dh13c4.minhduc.backend.today.WorkText;
import java.util.ArrayList;
import java.util.List;

/**
 * Chu cua cac tin tra loi lenh (SRS TG5), lop thuan. Chu thuong nhu tin nhac (R12). Cach viet tung su kien, tung viec
 * nam o {@link WorkText}. Chi co ten, gio va trang thai: mo ta va dia diem khong di qua Telegram.
 */
final class TelegramMessages {

    private TelegramMessages() {
    }

    /** /homnay: su kien, viec den han hom nay, viec dang lam, giong trang Hom nay (T5, T6); viec qua han chi ghi so. */
    static String today(TodayResponse page) {
        List<String> lines = new ArrayList<>();
        lines.add("Hôm nay: " + WorkText.day(page.today()) + ", " + WorkText.time(page.now()));
        WorkText.addEvents(lines, page, false);
        WorkText.addDueToday(lines, page);
        WorkText.addInProgress(lines, page);
        lines.add("");
        lines.add("Quá hạn: " + WorkText.allOverdue(page).size() + ", xem /" + TelegramCommand.OVERDUE.keyword());
        lines.add("Xong trong 7 ngày: " + page.doneLast7Days());
        lines.add("7 ngày tới: xem /" + TelegramCommand.NEXT_DAYS.keyword());
        return String.join("\n", lines);
    }

    /** /tre: moi viec qua han, han cu nhat truoc (T5). */
    static String overdue(TodayResponse page) {
        List<TodayTaskResponse> overdue = WorkText.allOverdue(page);
        List<String> lines = new ArrayList<>();
        lines.add("Quá hạn: " + overdue.size() + " việc, tính đến " + WorkText.time(page.now()) + " "
                + WorkText.day(page.today()));
        overdue.forEach(item -> lines.add(WorkText.BULLET + WorkText.task(item, true)));
        return String.join("\n", lines);
    }

    /** /tuan: tung ngay co su kien hoac viec co han, giong trang Lich (E6, T11). */
    static String nextDays(AgendaResponse agenda) {
        List<String> lines = new ArrayList<>();
        lines.add("7 ngày tới: " + WorkText.date(agenda.from()) + " đến " + WorkText.date(agenda.to()));
        WorkText.addDays(lines, agenda, false);
        return String.join("\n", lines);
    }
}
