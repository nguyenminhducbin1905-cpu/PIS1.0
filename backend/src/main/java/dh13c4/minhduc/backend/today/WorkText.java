package dh13c4.minhduc.backend.today;

import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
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
 * Cach viet su kien va viec thanh chu, dung chung cho bot Telegram (SRS TG5) va trang Tro ly (SRS H4), de hoi noi nao
 * cung ra cung mot cau tra loi. Lop thuan: chi ghep chu tu du lieu service da tinh, theo dung thu tu service tra ve;
 * khong tu phan loai, khong tinh lai. Mo ta khong bao gio co; dia diem chi co khi noi goi xin (withPlace).
 */
public final class WorkText {

    public static final String BULLET = "• ";
    public static final String INDENT = "   ";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<String> WEEKDAYS =
            List.of("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật");

    private WorkText() {
    }

    // ---- Ngay gio ----

    public static String date(LocalDate date) {
        return date.format(DATE);
    }

    /** "23/12", giong dong viec qua han tren web. */
    public static String shortDate(LocalDate date) {
        return date.format(SHORT_DATE);
    }

    /** "Thứ Tư, 23/12/2026", giong tieu de ngay tren web. */
    public static String day(LocalDate date) {
        return weekday(date) + ", " + date(date);
    }

    /** "Thứ Tư 23/12", cho cau ngan ve mot ngay gan (SRS P4). */
    public static String shortDay(LocalDate date) {
        return weekday(date) + " " + shortDate(date);
    }

    private static String weekday(LocalDate date) {
        return WEEKDAYS.get(date.getDayOfWeek().getValue() - 1);
    }

    public static String time(LocalTime time) {
        return time.format(TIME);
    }

    // ---- Cac muc cua trang Hom nay ----

    /** Muc "Sự kiện hôm nay": tung su kien kem task gan voi no (T6). */
    public static void addEvents(List<String> lines, TodayResponse page, boolean withPlace) {
        addSection(lines, "Sự kiện hôm nay", page.events().size());
        for (TodayEventResponse row : page.events()) {
            lines.add(BULLET + event(row.item(), withPlace));
            if (row.task() != null) {
                lines.add(INDENT + (row.task().overdue() ? "Task quá hạn: " : "Task: ") + task(row.task(), true));
            } else if (row.linkedTaskTitle() != null) {
                lines.add(INDENT + "Task: " + row.linkedTaskTitle() + " (" + status(row.linkedTaskStatus()) + ")");
            }
        }
    }

    public static void addDueToday(List<String> lines, TodayResponse page) {
        addTasks(lines, "Đến hạn hôm nay", page.dueToday(), false);
    }

    public static void addInProgress(List<String> lines, TodayResponse page) {
        addTasks(lines, "Đang làm", page.inProgress(), true);
    }

    /**
     * Moi viec qua han, ke ca viec gan mot su kien hom nay: trang Hom nay hien viec do trong dong su kien nen khong lap
     * lai o muc Qua han (T6), con mot danh sach rieng thi phai ke du.
     */
    public static List<TodayTaskResponse> allOverdue(TodayResponse page) {
        return withEventTasks(page.overdue(), page, TodayTaskResponse::overdue);
    }

    /** Moi viec con den han hom nay, ke ca viec gan mot su kien hom nay. */
    public static List<TodayTaskResponse> allDueToday(TodayResponse page) {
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

    // ---- Lich ----

    /** Tung ngay co su kien hoac viec co han, giong trang Lich (E6, T11); ngay trong thi bo qua. */
    public static void addDays(List<String> lines, AgendaResponse agenda, boolean withPlace) {
        boolean empty = true;
        for (AgendaDayResponse day : agenda.days()) {
            if (day.items().isEmpty() && day.tasks().isEmpty()) {
                continue;
            }
            empty = false;
            lines.add("");
            lines.add(day(day.date()));
            for (AgendaItemResponse item : day.items()) {
                lines.add(BULLET + event(item, withPlace));
                day.tasks().stream()
                        .filter(due -> item.event().id().equals(due.eventId()))
                        .forEach(due -> lines.add(INDENT + "Task: " + task(due.task(), false)));
            }
            day.tasks().stream()
                    .filter(due -> due.eventId() == null)
                    .forEach(due -> lines.add(BULLET + task(due.task(), false)));
        }
        if (empty) {
            lines.add("Không có sự kiện hay việc có hạn.");
        }
    }

    // ---- Tung dong ----

    /** Mot muc: dong trong, "Đang làm: 2", roi tung viec. */
    public static void addTasks(List<String> lines, String title, List<TodayTaskResponse> tasks, boolean withDate) {
        addSection(lines, title, tasks.size());
        tasks.forEach(item -> lines.add(BULLET + task(item, withDate)));
    }

    public static void addSection(List<String> lines, String title, int count) {
        lines.add("");
        lines.add(title + ": " + count);
    }

    /** "09:00–11:00: Họp nhóm"; cach ghi gio giong web (timeRangeLabel trong local-date.ts). */
    private static String event(AgendaItemResponse item, boolean withPlace) {
        String place = item.event().location();
        return timing(item) + ": " + item.event().title()
                + (withPlace && place != null && !place.isBlank() ? " (" + place.strip() + ")" : "");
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
    public static String task(TodayTaskResponse item, boolean withDate) {
        TaskResponse task = item.task();
        List<String> details = new ArrayList<>();
        if (item.effectiveDueDate() != null) {
            details.add("hạn " + (withDate ? date(item.effectiveDueDate()) + " " : "")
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
}
