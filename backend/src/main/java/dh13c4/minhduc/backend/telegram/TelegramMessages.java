package dh13c4.minhduc.backend.telegram;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TodayEventResponse;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Chu cua cac tin tra loi lenh (SRS TG5), lop thuan. Chi ghep chu tu du lieu service da tinh, theo dung thu tu service
 * tra ve; khong tu phan loai, khong tinh lai. Chu thuong nhu tin nhac (R12). Chi co ten, gio va trang thai: mo ta va
 * dia diem khong di qua Telegram. Cac muc cua trang Hom nay dung chung voi tin buoi sang ({@link ButlerMessages}).
 */
final class TelegramMessages {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<String> WEEKDAYS =
            List.of("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật");
    private static final String BULLET = "• ";
    private static final String INDENT = "   ";

    private TelegramMessages() {
    }

    /** /homnay: su kien, viec den han hom nay, viec dang lam, giong trang Hom nay (T5, T6); viec qua han chi ghi so. */
    static String today(TodayResponse page) {
        List<String> lines = new ArrayList<>();
        lines.add("Hôm nay: " + day(page.today()) + ", " + time(page.now()));
        addEvents(lines, page);
        addDueToday(lines, page);
        addInProgress(lines, page);
        lines.add("");
        lines.add("Quá hạn: " + allOverdue(page).size() + ", xem /" + TelegramCommand.OVERDUE.keyword());
        lines.add("Xong trong 7 ngày: " + page.doneLast7Days());
        lines.add("7 ngày tới: xem /" + TelegramCommand.NEXT_DAYS.keyword());
        return String.join("\n", lines);
    }

    /** Muc "Sự kiện hôm nay": tung su kien kem task gan voi no (T6). */
    static void addEvents(List<String> lines, TodayResponse page) {
        addSection(lines, "Sự kiện hôm nay", page.events().size());
        for (TodayEventResponse row : page.events()) {
            lines.add(BULLET + event(row.item()));
            if (row.task() != null) {
                lines.add(INDENT + (row.task().overdue() ? "Task quá hạn: " : "Task: ") + task(row.task(), true));
            } else if (row.linkedTaskTitle() != null) {
                lines.add(INDENT + "Task: " + row.linkedTaskTitle() + " (" + status(row.linkedTaskStatus()) + ")");
            }
        }
    }

    static void addDueToday(List<String> lines, TodayResponse page) {
        addSection(lines, "Đến hạn hôm nay", page.dueToday().size());
        page.dueToday().forEach(item -> lines.add(BULLET + task(item, false)));
    }

    static void addInProgress(List<String> lines, TodayResponse page) {
        addSection(lines, "Đang làm", page.inProgress().size());
        page.inProgress().forEach(item -> lines.add(BULLET + task(item, true)));
    }

    /** /tre: moi viec qua han, han cu nhat truoc (T5). */
    static String overdue(TodayResponse page) {
        List<TodayTaskResponse> overdue = allOverdue(page);
        List<String> lines = new ArrayList<>();
        lines.add("Quá hạn: " + overdue.size() + " việc, tính đến " + time(page.now()) + " " + day(page.today()));
        overdue.forEach(item -> lines.add(BULLET + task(item, true)));
        return String.join("\n", lines);
    }

    /**
     * Moi viec qua han, ke ca viec gan mot su kien hom nay: trang Hom nay hien viec do trong dong su kien nen khong lap
     * lai o muc Qua han (T6), con mot tin rieng thi phai ke du.
     */
    static List<TodayTaskResponse> allOverdue(TodayResponse page) {
        return withEventTasks(page.overdue(), page, TodayTaskResponse::overdue);
    }

    /** Moi viec con den han hom nay, ke ca viec gan mot su kien hom nay. */
    static List<TodayTaskResponse> allDueToday(TodayResponse page) {
        return withEventTasks(
                page.dueToday(), page, item -> !item.overdue() && page.today().equals(item.effectiveDueDate()));
    }

    private static List<TodayTaskResponse> withEventTasks(
            List<TodayTaskResponse> section, TodayResponse page, Predicate<TodayTaskResponse> wanted) {
        Stream<TodayTaskResponse> eventTasks =
                page.events().stream().map(TodayEventResponse::task).filter(Objects::nonNull).filter(wanted);
        return Stream.concat(section.stream(), eventTasks)
                .sorted(Comparator.comparing(TodayTaskResponse::effectiveDueAt))
                .toList();
    }

    /** /tuan: tung ngay co su kien hoac viec co han, giong trang Lich (E6, T11); ngay trong thi bo qua. */
    static String nextDays(AgendaResponse agenda) {
        List<String> lines = new ArrayList<>();
        lines.add("7 ngày tới: " + agenda.from().format(DATE) + " đến " + agenda.to().format(DATE));
        for (AgendaDayResponse day : agenda.days()) {
            if (day.items().isEmpty() && day.tasks().isEmpty()) {
                continue;
            }
            lines.add("");
            lines.add(day(day.date()));
            for (AgendaItemResponse item : day.items()) {
                lines.add(BULLET + event(item));
                day.tasks().stream()
                        .filter(due -> item.event().id().equals(due.eventId()))
                        .forEach(due -> lines.add(INDENT + "Task: " + task(due.task(), false)));
            }
            day.tasks().stream()
                    .filter(due -> due.eventId() == null)
                    .forEach(due -> lines.add(BULLET + task(due.task(), false)));
        }
        if (lines.size() == 1) {
            lines.add("Không có sự kiện hay việc có hạn.");
        }
        return String.join("\n", lines);
    }

    private static void addSection(List<String> lines, String title, int count) {
        lines.add("");
        lines.add(title + ": " + count);
    }

    /** "09:00–11:00: Họp nhóm"; cach ghi gio giong web (timeRangeLabel trong local-date.ts). */
    private static String event(AgendaItemResponse item) {
        return timing(item) + ": " + item.event().title();
    }

    private static String timing(AgendaItemResponse item) {
        if (item.event().allDay()) {
            return "Cả ngày";
        }
        LocalTime start = item.startTime();
        LocalTime end = item.endTime();
        if (start != null && end != null) {
            return start.equals(end) ? time(start) : time(start) + "–" + time(end);
        }
        String from = start != null ? time(start) : "hôm trước";
        String to = end != null ? time(end) : item.continuesToNextDay() ? "hôm sau" : "hết ngày";
        return from + " → " + to;
    }

    /** Vi du: Nộp CV (hạn 23:59, thuộc "Xin việc", đang làm 40%, ưu tiên cao, bị chặn bởi "Viết CV"). */
    private static String task(TodayTaskResponse item, boolean withDate) {
        TaskResponse task = item.task();
        List<String> details = new ArrayList<>();
        if (item.effectiveDueDate() != null) {
            details.add("hạn " + (withDate ? item.effectiveDueDate().format(DATE) + " " : "")
                    + time(item.effectiveDueTime()));
        }
        if (item.parentTitle() != null) {
            details.add("thuộc \"" + item.parentTitle() + "\"");
        }
        if (task.status() == TaskStatus.IN_PROGRESS) {
            details.add("đang làm " + task.progress() + "%");
        }
        if (task.priority() == Priority.HIGH) {
            details.add("ưu tiên cao");
        }
        if (task.blocked()) {
            details.add("bị chặn bởi \"" + task.blockedByTitle() + "\"");
        }
        return details.isEmpty() ? task.title() : task.title() + " (" + String.join(", ", details) + ")";
    }

    /** Ten trang thai, cung chu voi web (task-labels.ts). */
    private static String status(TaskStatus status) {
        return switch (status) {
            case TODO -> "chưa làm";
            case IN_PROGRESS -> "đang làm";
            case DONE -> "xong";
            case CANCELLED -> "đã hủy";
        };
    }

    /** "Thứ Tư, 23/12/2026", giong tieu de ngay tren web. */
    static String day(LocalDate date) {
        return WEEKDAYS.get(date.getDayOfWeek().getValue() - 1) + ", " + date.format(DATE);
    }

    static String time(LocalTime time) {
        return time.format(TIME);
    }
}
