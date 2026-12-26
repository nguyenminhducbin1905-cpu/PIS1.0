package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.today.TodayEventResponse;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import dh13c4.minhduc.backend.today.WorkText;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Loi cua quan gia (SRS QG1, QG3, QG4), lop thuan: xung "tôi", goi chu la "cậu chủ". Moi cau soan san; so, ten viec va
 * gio lay tu du lieu service da tinh, khong tu dem lai.
 */
final class ButlerMessages {

    static final String FAILED =
            "Thưa cậu, tôi chưa đọc được sổ vì PIS đang gặp lỗi. Cậu thử lại sau, hoặc xem log máy chủ.";

    static final String HOW_TO_CALL_CLAUDE = "Claude chỉ lên tiếng khi cậu gọi. Trong nhóm Telegram, cậu nhắn \"hỏi"
            + " Claude: \" rồi câu hỏi; trên web thì mở mục Claude ở trang Trợ lý. Tôi cho cậu xem trước, cậu bấm gửi"
            + " thì Claude mới nhận được.";

    private static final List<String> HERE = List.of(
            "Tôi đây, AI PIS đây thưa cậu chủ. Cậu cần gì ạ?", "Có tôi, AI PIS đây. Cậu chủ cứ nói.");

    /** Vai cau cho cung mot y, doi theo phut (hoac theo ngay) de khong nghe nhu may tra loi tu dong. */
    private static final List<String> THANKS =
            List.of("Đó là việc của tôi, thưa cậu.", "Cậu khách sáo quá, cậu chủ.", "Rất hân hạnh, thưa cậu.");
    private static final List<String> PRAISE = List.of(
            "Cậu quá khen. Tôi chỉ giữ sổ, việc đều là cậu làm.", "Cảm ơn cậu chủ, tôi sẽ cố giữ phong độ.");
    private static final List<String> ACKNOWLEDGE = List.of("Vâng, thưa cậu.", "Tôi rõ rồi, thưa cậu.");
    private static final List<String> MORNING_CLOSING =
            List.of("Chúc cậu một ngày suôn sẻ.", "Cần gì cậu cứ gọi tôi.", "Cậu nhớ ăn sáng.");

    /** Tu gio nay moi la sang; truoc do van la dem cua hom truoc. */
    private static final int MORNING_STARTS = 4;

    private ButlerMessages() {
    }

    static String notUnderstood() {
        return "Thưa cậu, câu này tôi chưa hiểu. " + commands();
    }

    /** Buoi sang ke tiep, de "ngủ ngon" noi dung ngay: ngay mai, hoac chinh hom nay khi da qua nua dem. */
    static LocalDate nextMorning(TodayResponse page) {
        return page.now().getHour() < MORNING_STARTS ? page.today() : page.today().plusDays(1);
    }

    /**
     * Tra loi mot cau xa giao (QG3).
     *
     * @param nextDay lich cua ngay {@link #nextMorning}
     */
    static String reply(SmallTalk talk, TodayResponse page, AgendaDayResponse nextDay) {
        int minute = page.now().getMinute();
        return switch (talk) {
            case ACKNOWLEDGE -> pick(ACKNOWLEDGE, minute);
            case GREETING -> greeting(page.now()) + " " + situation(page);
            case CALLED -> pick(HERE, minute);
            case PRAISE -> pick(PRAISE, minute);
            case WISHES -> "Cảm ơn cậu chủ, chúc cậu cũng vậy.";
            case THANKS -> pick(THANKS, minute);
            case HOW_ARE_YOU -> "Tôi vẫn khỏe, cảm ơn cậu đã hỏi. " + overdue(page)
                    .map(tasks -> "Chỉ có sổ việc là hơi mệt: " + tasks)
                    .orElse("Sổ không có việc nào trễ nên tôi khá thong thả.");
            case TIRED -> "Cậu nghỉ một lát đi, sổ việc để tôi trông.\n" + dueToday(page);
            case INTRODUCE -> "Tôi là PIS, quản gia của cậu. Tôi giữ lịch và sổ việc, việc nào sắp đến hạn tôi nhắc"
                    + " trước 1 giờ. Cậu nhờ tôi thêm lịch, thêm việc, dời giờ hay ghi lời dặn cũng được. "
                    + commands();
            case GOODBYE -> "Cậu đi cẩn thận. Việc nào sắp đến hạn tôi sẽ nhắn.";
            case GOOD_NIGHT -> "Chúc cậu ngủ ngon. " + firstThing(nextDay, nextDay.date().equals(page.today()));
            case DONE -> "Cậu làm tốt lắm. Đánh dấu xong thì tôi chưa làm qua tin nhắn được, cậu bấm ở trang"
                    + " Hôm nay giúp tôi.";
        };
    }

    /**
     * Tin buoi sang (QG4): loi chao, roi cac muc cua trang Hom nay co viec, cung cach ghi voi /homnay.
     *
     * @param late gui muon hon gio hen (may vua bat, hoac cac lan gui truoc bi loi)
     */
    static String morning(TodayResponse page, boolean late) {
        List<String> lines = new ArrayList<>();
        lines.add("Chào buổi sáng, cậu chủ. Hôm nay là " + WorkText.day(page.today()) + "."
                + (late ? " Tôi báo hơi muộn, cậu thông cảm." : ""));
        if (page.events().isEmpty() && page.dueToday().isEmpty()) {
            lines.add("");
            lines.add("Hôm nay lịch trống và không có việc nào đến hạn.");
        }
        if (!page.events().isEmpty()) {
            WorkText.addEvents(lines, page, false);
        }
        if (!page.dueToday().isEmpty()) {
            WorkText.addDueToday(lines, page);
        }
        if (!page.inProgress().isEmpty()) {
            WorkText.addInProgress(lines, page);
        }
        lines.add("");
        overdue(page).ifPresent(tasks -> lines.add("Có " + tasks));
        lines.add(pick(MORNING_CLOSING, page.today().getDayOfYear()));
        return String.join("\n", lines);
    }

    private static String commands() {
        List<String> lines = new ArrayList<>(List.of("Cậu cứ hỏi tôi bằng câu bình thường, hoặc gọi:"));
        for (TelegramCommand command : TelegramCommand.values()) {
            lines.add("/" + command.keyword() + ": " + command.description());
        }
        return String.join("\n", lines);
    }

    private static String greeting(LocalTime now) {
        if (now.getHour() >= 23 || now.getHour() < MORNING_STARTS) {
            return "Khuya rồi, cậu chủ.";
        }
        return "Chào buổi " + partOfDay(now) + ", cậu chủ.";
    }

    private static String partOfDay(LocalTime time) {
        int hour = time.getHour();
        if (hour < MORNING_STARTS) {
            return "rạng sáng";
        }
        if (hour < 11) {
            return "sáng";
        }
        if (hour < 13) {
            return "trưa";
        }
        return hour < 18 ? "chiều" : "tối";
    }

    /** Dieu quan gia nen noi ngay: viec con lai hom nay, lich ke tiep, viec dang tre. */
    private static String situation(TodayResponse page) {
        List<String> lines = new ArrayList<>(List.of(dueToday(page)));
        page.events().stream()
                .map(TodayEventResponse::item)
                .filter(item -> item.startTime() != null && item.startTime().isAfter(page.now()))
                .findFirst()
                .ifPresent(item -> lines.add("Tiếp theo cậu có " + item.event().title() + " lúc "
                        + WorkText.time(item.startTime()) + "."));
        overdue(page).ifPresent(tasks -> lines.add("Có " + tasks));
        return String.join("\n", lines);
    }

    private static String dueToday(TodayResponse page) {
        List<TodayTaskResponse> due = WorkText.allDueToday(page);
        if (due.isEmpty()) {
            return "Hôm nay cậu không còn việc nào đến hạn.";
        }
        return "Hôm nay cậu còn " + due.size() + (due.size() == 1 ? " việc: " : " việc, gần nhất là ")
                + due.getFirst().task().title() + ", hạn " + WorkText.time(due.getFirst().effectiveDueTime())
                + ".";
    }

    /** "2 việc đang trễ, khi nào rảnh cậu xem /tre."; rong khi khong co viec nao tre. */
    private static Optional<String> overdue(TodayResponse page) {
        int late = WorkText.allOverdue(page).size();
        return late == 0
                ? Optional.empty()
                : Optional.of(
                        late + " việc đang trễ, khi nào rảnh cậu xem /" + TelegramCommand.OVERDUE.keyword() + ".");
    }

    /** Viec dau tien cua ngay ke tiep: su kien co gio, roi su kien ca ngay, roi so viec den han. */
    private static String firstThing(AgendaDayResponse day, boolean afterMidnight) {
        String when = afterMidnight ? "nay" : "mai";
        Optional<AgendaItemResponse> timed =
                day.items().stream().filter(item -> item.startTime() != null).findFirst();
        if (timed.isPresent()) {
            LocalTime start = timed.get().startTime();
            String part = partOfDay(start);
            return part.substring(0, 1).toUpperCase() + part.substring(1) + " " + when + " cậu có "
                    + timed.get().event().title() + " lúc " + WorkText.time(start) + ".";
        }
        String date = afterMidnight ? "Hôm nay" : "Mai";
        Optional<AgendaItemResponse> allDay =
                day.items().stream().filter(item -> item.event().allDay()).findFirst();
        if (allDay.isPresent()) {
            return date + " cả ngày cậu có " + allDay.get().event().title() + ".";
        }
        return day.tasks().isEmpty()
                ? date + " lịch trống, cậu cứ ngủ thêm một chút."
                : date + " cậu có " + day.tasks().size() + " việc đến hạn.";
    }

    private static String pick(List<String> choices, int number) {
        return choices.get(number % choices.size());
    }
}
