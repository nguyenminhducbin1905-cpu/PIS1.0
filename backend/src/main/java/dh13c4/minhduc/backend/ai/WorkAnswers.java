package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;
import dh13c4.minhduc.backend.common.DateRanges;
import dh13c4.minhduc.backend.dashboard.DashboardResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.OutcomesResponse;
import dh13c4.minhduc.backend.dashboard.DashboardResponse.PostponementsResponse;
import dh13c4.minhduc.backend.dashboard.DashboardService;
import dh13c4.minhduc.backend.event.AgendaDayResponse;
import dh13c4.minhduc.backend.event.AgendaItemResponse;
import dh13c4.minhduc.backend.event.AgendaResponse;
import dh13c4.minhduc.backend.event.AgendaTaskResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.project.ProjectResponse;
import dh13c4.minhduc.backend.today.AgendaTasks;
import dh13c4.minhduc.backend.today.ProjectTasks;
import dh13c4.minhduc.backend.today.TodayResponse;
import dh13c4.minhduc.backend.today.TodayService;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import dh13c4.minhduc.backend.today.WorkText;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/**
 * Tra loi mot loi goi cua phieu (SRS H2, H4). So va danh sach lay tu dung service cua web roi in theo khuon co san;
 * khong con so nao do 4B viet. Dong "Tôi hiểu" noi ro da xem gi, vi 4B chon nham ham thi so van dung nhung cho cau
 * khac.
 */
@Component
class WorkAnswers {

    static final String UNKNOWN = "Không biết: PIS chưa có dữ liệu này";
    static final String NO_SEARCH_YET = "Tôi chưa tìm trong Memory được, phần này làm ở bước 7 của PIS 2.0";
    private static final String INBOX = "Inbox";

    private final TodayService todayService;
    private final DashboardService dashboardService;
    private final EventService eventService;
    private final AgendaTasks agendaTasks;
    private final ProjectTasks projectTasks;
    private final AccountTimeZone accountTimeZone;

    WorkAnswers(
            TodayService todayService,
            DashboardService dashboardService,
            EventService eventService,
            AgendaTasks agendaTasks,
            ProjectTasks projectTasks,
            AccountTimeZone accountTimeZone) {
        this.todayService = todayService;
        this.dashboardService = dashboardService;
        this.eventService = eventService;
        this.agendaTasks = agendaTasks;
        this.projectTasks = projectTasks;
        this.accountTimeZone = accountTimeZone;
    }

    /** @param projects moi Project, xep theo ten; call.project() la ten mot trong so do, hoac rong */
    AnswerResponse answer(SlipCall call, List<ProjectResponse> projects) {
        ProjectResponse project = projects.stream()
                .filter(candidate -> candidate.name().equals(call.project()))
                .findFirst()
                .orElse(null);
        return switch (call.fn()) {
            case TODAY -> today();
            case STATS -> stats(call.time());
            case AGENDA -> agenda(call.time(), project);
            case TASKS -> project == null ? allTasks(projects) : tasksOf(project);
            case SEARCH -> plain(call.fn(), "tìm \"" + call.keyword() + "\" trong Memory", NO_SEARCH_YET);
            case NONE -> plain(call.fn(), "câu này nằm ngoài dữ liệu của PIS", UNKNOWN);
        };
    }

    // ---- TODAY ----

    private AnswerResponse today() {
        TodayResponse page = todayService.today();
        List<String> lines = new ArrayList<>();
        WorkText.addEvents(lines, page, true);
        WorkText.addTasks(lines, "Quá hạn", WorkText.allOverdue(page), true);
        WorkText.addDueToday(lines, page);
        WorkText.addInProgress(lines, page);
        lines.add("");
        lines.add("Xong trong 7 ngày: " + page.doneLast7Days());
        return plain(AiFunction.TODAY, "việc hôm nay, " + WorkText.day(page.today()), text(lines));
    }

    // ---- STATS ----

    private AnswerResponse stats(DateSpan asked) {
        DateSpan time = asked == null ? null : viewable(asked, false);
        DashboardResponse page =
                dashboardService.dashboard(time == null ? null : time.from(), time == null ? null : time.to());
        List<String> lines = new ArrayList<>(List.of(
                "Xong: " + page.flow().done() + " việc",
                "Tạo mới: " + page.flow().created() + " việc",
                "Hủy: " + page.flow().cancelled() + " việc",
                ""));
        addOutcomes(lines, page.outcomes());
        lines.add("");
        addPostponements(lines, page.postponements());
        return new AnswerResponse("số liệu " + range(page.from(), page.to(), asked == null), AiFunction.STATS,
                page.from(), page.to(), null, null, text(lines));
    }

    /** Cac han trong ky (S7), cung cach goi ten voi trang Thong ke. */
    private static void addOutcomes(List<String> lines, OutcomesResponse outcomes) {
        if (outcomes.denominator() == 0) {
            lines.add("Đúng hạn: chưa có hạn nào trong kỳ có kết quả");
            return;
        }
        int onTime = outcomes.onTimeNotPostponed() + outcomes.onTimePostponed();
        lines.add("Đúng hạn: " + onTime + "/" + outcomes.denominator()
                + (outcomes.onTimeRate() == null ? "" : " (" + outcomes.onTimeRate() + "%)"));
        lines.add(WorkText.BULLET + "Đúng hạn, chưa dời: " + outcomes.onTimeNotPostponed());
        lines.add(WorkText.BULLET + "Đúng hạn, đã dời: " + outcomes.onTimePostponed());
        lines.add(WorkText.BULLET + "Xong trễ: " + outcomes.late());
        lines.add(WorkText.BULLET + "Còn mở, quá hạn: " + outcomes.overdueOpen());
        lines.add(WorkText.BULLET + "Hủy sau hạn: " + outcomes.cancelledAfterDue());
    }

    private static void addPostponements(List<String> lines, PostponementsResponse postponements) {
        lines.add("Dời hạn: " + postponements.count() + " lần, " + postponements.tasks() + " việc");
        postponements.top().forEach(task -> lines.add(WorkText.BULLET + task.title()
                + (task.parentTitle() == null ? "" : " (thuộc \"" + task.parentTitle() + "\")") + ": "
                + task.count() + " lần"));
    }

    // ---- AGENDA ----

    private AnswerResponse agenda(DateSpan asked, ProjectResponse project) {
        DateSpan time = asked == null ? null : viewable(asked, true);
        AgendaResponse agenda = agendaTasks.withDueTasks(
                eventService.agenda(time == null ? null : time.from(), time == null ? null : time.to()));
        if (project != null) {
            agenda = onlyOf(project.id(), agenda);
        }
        List<String> lines = new ArrayList<>();
        WorkText.addDays(lines, agenda, true);
        String understood = "lịch và việc có hạn " + range(agenda.from(), agenda.to(), asked == null)
                + (project == null ? "" : ", dự án " + project.name());
        return new AnswerResponse(understood, AiFunction.AGENDA, agenda.from(), agenda.to(),
                project == null ? null : project.id(), project == null ? null : project.name(), text(lines));
    }

    /** Su kien va viec cua mot Project; viec gan mot su kien bi loc di thi thanh dong rieng, khong bien mat theo. */
    private static AgendaResponse onlyOf(Long projectId, AgendaResponse agenda) {
        List<AgendaDayResponse> days = agenda.days().stream()
                .map(day -> {
                    List<AgendaItemResponse> items = day.items().stream()
                            .filter(item -> projectId.equals(item.event().projectId()))
                            .toList();
                    Set<Long> shown = items.stream().map(item -> item.event().id()).collect(Collectors.toSet());
                    List<AgendaTaskResponse> tasks = day.tasks().stream()
                            .filter(due -> projectId.equals(due.task().task().projectId()))
                            .map(due -> shown.contains(due.eventId()) ? due : new AgendaTaskResponse(due.task(), null))
                            .toList();
                    return new AgendaDayResponse(day.date(), items, tasks);
                })
                .toList();
        return new AgendaResponse(agenda.timezone(), agenda.today(), agenda.from(), agenda.to(), days);
    }

    // ---- TASKS ----

    private AnswerResponse tasksOf(ProjectResponse project) {
        List<TodayTaskResponse> tasks = projectTasks.of(project.id());
        List<String> lines = new ArrayList<>();
        if (project.status() != WorkStatus.ACTIVE) {
            lines.add(project.status() == WorkStatus.COMPLETED ? "Dự án này đã hoàn thành" : "Dự án này đã cất");
        }
        if (project.progress() != null) {
            lines.add("Tiến độ: " + project.progress() + "%");
        }
        addOpenTasks(lines, "Đang mở", tasks);
        List<TodayTaskResponse> done = leaves(tasks).filter(item -> !item.task().status().isOpen()).toList();
        WorkText.addSection(lines, "Đã xong", done.size());
        ZoneId zone = accountTimeZone.current();
        done.forEach(item -> lines.add(WorkText.BULLET + item.task().title() + " (xong "
                + WorkText.date(EventTimes.toLocalDateTime(item.task().completedAt(), zone).toLocalDate())
                + (item.parentTitle() == null ? "" : ", thuộc \"" + item.parentTitle() + "\"") + ")"));
        return new AnswerResponse("các việc của dự án " + project.name(), AiFunction.TASKS, null, null, project.id(),
                project.name(), text(lines));
    }

    /** Cau hoi khong ro Project nao: moi viec dang mo, gom theo Project con hoat dong; Inbox o cuoi. */
    private AnswerResponse allTasks(List<ProjectResponse> projects) {
        List<TodayTaskResponse> tasks = projectTasks.of(null);
        List<String> lines = new ArrayList<>();
        projects.stream()
                .filter(project -> project.status() == WorkStatus.ACTIVE)
                .forEach(project -> addOpenTasks(lines, project.name(), in(project.id(), tasks)));
        addOpenTasks(lines, INBOX, in(null, tasks));
        return plain(AiFunction.TASKS, "các việc đang mở của mọi dự án", text(lines));
    }

    private static List<TodayTaskResponse> in(Long projectId, List<TodayTaskResponse> tasks) {
        return tasks.stream().filter(item -> Objects.equals(projectId, item.task().projectId())).toList();
    }

    /** Viec cha roi cac viec con dang mo cua no. So dem chi tinh viec la, nhu trang Hom nay va Thong ke (T3, S4). */
    private static void addOpenTasks(List<String> lines, String title, List<TodayTaskResponse> tasks) {
        List<TodayTaskResponse> open = tasks.stream().filter(item -> item.task().status().isOpen()).toList();
        Map<Long, List<TodayTaskResponse>> children = open.stream()
                .filter(item -> item.task().parentTaskId() != null)
                .collect(Collectors.groupingBy(item -> item.task().parentTaskId()));
        WorkText.addSection(lines, title, (int) leaves(open).count());
        open.stream().filter(item -> item.task().parentTaskId() == null).forEach(item -> {
            lines.add(WorkText.BULLET + openTask(item));
            children.getOrDefault(item.task().id(), List.of())
                    .forEach(child -> lines.add(WorkText.INDENT + "Việc con: " + openTask(withoutParent(child))));
        });
    }

    private static String openTask(TodayTaskResponse item) {
        return WorkText.task(item, true) + (item.overdue() ? ", đang trễ" : "");
    }

    /** Dong viec con nam ngay duoi viec cha nen khong ghi lai ten viec cha. */
    private static TodayTaskResponse withoutParent(TodayTaskResponse item) {
        return new TodayTaskResponse(item.task(), item.effectiveDueAt(), item.effectiveDueDate(),
                item.effectiveDueTime(), item.dueSource(), null, item.overdue());
    }

    private static Stream<TodayTaskResponse> leaves(List<TodayTaskResponse> tasks) {
        return tasks.stream().filter(item -> !item.task().hasEligibleSubtasks());
    }

    // ---- Dung chung ----

    private static AnswerResponse plain(AiFunction fn, String understood, String text) {
        return new AnswerResponse(understood, fn, null, null, null, null, text);
    }

    private static String text(List<String> lines) {
        return String.join("\n", lines).strip();
    }

    private static String range(LocalDate from, LocalDate to, boolean assumed) {
        String text = from.equals(to)
                ? WorkText.day(from)
                : "từ " + WorkText.date(from) + " đến " + WorkText.date(to);
        return assumed ? text + " (câu hỏi không nói ngày)" : text;
    }

    /**
     * Khoang ma service nhan duoc: khong nguoc ("0 ngày tới") va khong qua {@link DateRanges#MAX_DAYS} ngay ("20 tháng
     * qua"). Dai qua thi lich giu phan dau, thong ke giu phan cuoi; dong "Tôi hiểu" ghi khoang that su da xem.
     */
    private static DateSpan viewable(DateSpan asked, boolean keepStart) {
        if (asked.to().isBefore(asked.from())) {
            return DateSpan.of(asked.to());
        }
        LocalDate latest = asked.from().plusDays(DateRanges.MAX_DAYS - 1L);
        if (!asked.to().isAfter(latest)) {
            return asked;
        }
        return keepStart
                ? new DateSpan(asked.from(), latest)
                : new DateSpan(asked.to().minusDays(DateRanges.MAX_DAYS - 1L), asked.to());
    }
}
