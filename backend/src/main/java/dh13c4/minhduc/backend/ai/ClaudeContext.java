package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.dashboard.DashboardRules;
import dh13c4.minhduc.backend.event.EventResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.goal.GoalService;
import dh13c4.minhduc.backend.memory.MemoryService;
import dh13c4.minhduc.backend.project.ProjectResponse;
import dh13c4.minhduc.backend.project.ProjectService;
import dh13c4.minhduc.backend.tag.TagResponse;
import dh13c4.minhduc.backend.tag.TagService;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.TaskRescheduleHistory;
import dh13c4.minhduc.backend.task.TaskRescheduleHistoryRepository;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.ProjectTasks;
import dh13c4.minhduc.backend.today.TodayRules.DueSource;
import dh13c4.minhduc.backend.today.TodayTaskResponse;
import dh13c4.minhduc.backend.today.WorkText;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Context Builder muc "Claude" (SRS H9): NOI DUY NHAT dung phan du lieu gui ra ngoai. Chi nhung truong duoc doc o day
 * moi co the di ra; mo ta, ly do doi han, dia diem va Memory chi co khi chu mo cho dung lan gui do. AI trong nha khong
 * chon va khong tom tat phan nay.
 *
 * <p>Moi viec, su kien, Memory nam tron tren mot dong, de chu bo rieng tung dong o man xem truoc. Cach ghi giong 10
 * viec kho da do o buoc 3 (experiment/questions/hard.json).
 */
@Component
class ClaudeContext {

    /** "Viec da xong gan day" la trong may ngay qua. */
    private static final int FINISHED_DAYS = 60;
    /** Viec va lich trong may ngay toi la "gan": duoc giu truoc khi qua dai, va lich luon gui it nhat toi day. */
    private static final int SOON_DAYS = 14;
    /** Lich gui toi han xa nhat cua cac viec, nhung khong qua may ngay toi. */
    private static final int CALENDAR_DAYS = 60;
    /** Mo ta dai hon thi chi lay phan dau, nhu H5. */
    private static final int MAX_DETAIL = 1000;
    /** Ngay cach hom nay xa hon muc nay thi ghi ca nam, vi "18/12" luc do de hieu nham. */
    private static final int YEAR_AFTER_DAYS = 180;
    /**
     * Uoc tinh token tai may, vi hoi Claude de dem cung la gui du lieu di. 10 viec kho cua buoc 3 co tu 1,52 den 1,68
     * ky tu moi token; lay thap hon mot chut de con so that khong vuot tran.
     */
    private static final double CHARS_PER_TOKEN = 1.5;
    /** Phan danh cho dong hom nay, ten Project, tieu de cac muc va cac dong "con N viec". */
    private static final int FRAME_CHARS = 1000;
    /** Han chi co ngay thi gio la 23:59. */
    private static final LocalTime END_OF_DAY = LocalTime.of(23, 59);

    /** Thu tu giu lai khi ban gui qua dai (SRS H9): dung truoc thi giu truoc. */
    private enum Rank {
        MEMORY,
        OVERDUE,
        DUE_SOON,
        IN_PROGRESS,
        EVENT_SOON,
        FINISHED,
        OPEN_LATER,
        EVENT_LATER
    }

    /** Cac dong giu hoac bo cung nhau, vi du mot viec kem viec con cua no. items: so viec, su kien trong do. */
    private record Block(Rank rank, List<String> lines, int items) {

        private int chars() {
            return lines.stream().mapToInt(line -> line.length() + 1).sum();
        }
    }

    /** unit: goi cac muc la gi trong dong "con N ... nua". */
    private record Section(String title, String unit, List<Block> blocks) {
    }

    /** Nhung gi can de viet mot dong viec. */
    private record TaskFacts(
            ClaudePreviewRequest asked,
            Map<Long, ProjectResponse> projects,
            Map<Long, String> tags,
            Map<Long, List<TaskRescheduleHistory>> postponements,
            LocalDate today) {
    }

    private final ProjectTasks projectTasks;
    private final EventService eventService;
    private final ProjectService projectService;
    private final GoalService goalService;
    private final TagService tagService;
    private final MemoryService memoryService;
    private final TaskRescheduleHistoryRepository reschedules;
    private final ClaudeSettings settings;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    ClaudeContext(
            ProjectTasks projectTasks,
            EventService eventService,
            ProjectService projectService,
            GoalService goalService,
            TagService tagService,
            MemoryService memoryService,
            TaskRescheduleHistoryRepository reschedules,
            ClaudeSettings settings,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.projectTasks = projectTasks;
        this.eventService = eventService;
        this.projectService = projectService;
        this.goalService = goalService;
        this.tagService = tagService;
        this.memoryService = memoryService;
        this.reschedules = reschedules;
        this.settings = settings;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    static int tokens(String content) {
        return (int) Math.ceil(content.length() / CHARS_PER_TOKEN);
    }

    /** @param questionLength cau hoi cung nam trong tran cua lan gui */
    @Transactional(readOnly = true)
    public String build(ClaudePreviewRequest asked, int questionLength) {
        ZoneId zone = accountTimeZone.current();
        LocalDateTime now = EventTimes.toLocalDateTime(clock.instant(), zone);
        LocalDate today = now.toLocalDate();
        StringBuilder text = new StringBuilder("Hôm nay: " + WorkText.day(today) + ", "
                + WorkText.time(now.toLocalTime()) + ". T2 đến T7 là thứ Hai đến thứ Bảy, CN là Chủ nhật.");
        List<Section> sections = new ArrayList<>();
        LocalDate calendarEnd = today.plusDays(SOON_DAYS);
        if (asked.openTasks() || asked.finishedTasks()) {
            TaskFacts facts = facts(asked, today, zone);
            if (asked.projectId() != null) {
                text.append("\n\nDự án: ").append(project(asked.projectId())).append('.');
            }
            List<TodayTaskResponse> tasks = projectTasks.of(asked.projectId());
            if (asked.openTasks()) {
                List<TodayTaskResponse> open = tasks.stream().filter(item -> isOpen(item, facts)).toList();
                sections.add(new Section(
                        asked.projectId() == null ? "Việc chưa xong của mọi dự án" : "Việc chưa xong", "việc",
                        openTasks(open, facts)));
                calendarEnd = calendarEnd(open, today);
            }
            if (asked.finishedTasks()) {
                Instant from = EventTimes.startOfDay(today.minusDays(FINISHED_DAYS), zone);
                sections.add(new Section(
                        "Việc đã xong trong " + FINISHED_DAYS + " ngày qua, mới nhất trước", "việc",
                        finishedTasks(tasks, from, facts)));
            }
        }
        if (asked.calendar()) {
            sections.add(new Section(
                    "Lịch từ " + shortDate(today, today) + " đến " + shortDate(calendarEnd, today), "sự kiện",
                    events(calendarEnd, asked.eventDetails(), today)));
        }
        if (!asked.memoryIds().isEmpty()) {
            sections.add(new Section("Điều cần biết thêm", "điều", memories(asked.memoryIds())));
        }
        int room = (int) (settings.maxTokensIn() * CHARS_PER_TOKEN) - questionLength - FRAME_CHARS;
        List<Block> kept = keep(sections, room);
        sections.forEach(section -> write(text, section, kept));
        return text.toString();
    }

    // ---- Chon va ghep ----

    /** Muc nao khong con vua thi bo, roi xet tiep muc sau no theo thu tu cua {@link Rank}. */
    private static List<Block> keep(List<Section> sections, int room) {
        List<Block> kept = new ArrayList<>();
        int left = room;
        List<Block> byRank = sections.stream()
                .flatMap(section -> section.blocks().stream())
                .sorted(Comparator.comparing(Block::rank))
                .toList();
        for (Block block : byRank) {
            if (block.chars() <= left) {
                kept.add(block);
                left -= block.chars();
            }
        }
        return kept;
    }

    private static void write(StringBuilder text, Section section, List<Block> kept) {
        text.append("\n\n").append(section.title()).append(':');
        if (section.blocks().isEmpty()) {
            text.append(" không có");
            return;
        }
        int dropped = 0;
        for (Block block : section.blocks()) {
            if (kept.contains(block)) {
                block.lines().forEach(line -> text.append('\n').append(line));
            } else {
                dropped += block.items();
            }
        }
        if (dropped > 0) {
            text.append("\n(còn ").append(dropped).append(' ').append(section.unit())
                    .append(" nữa, không ghi vì bản gửi đã đủ dài)");
        }
    }

    // ---- Viec ----

    private TaskFacts facts(ClaudePreviewRequest asked, LocalDate today, ZoneId zone) {
        List<ProjectResponse> projects = projectService.list(null);
        return new TaskFacts(asked,
                projects.stream().collect(Collectors.toMap(ProjectResponse::id, Function.identity())),
                tagService.list().stream().collect(Collectors.toMap(TagResponse::id, TagResponse::name)),
                postponements(zone),
                today);
    }

    /** Xem moi Project thi bo viec dang mo cua Project da dong, nhu ham TASKS cua tro ly (H4). */
    private static boolean isOpen(TodayTaskResponse item, TaskFacts facts) {
        ProjectResponse project = facts.projects().get(item.task().projectId());
        return item.task().status().isOpen()
                && (facts.asked().projectId() != null || project == null || project.status() == WorkStatus.ACTIVE);
    }

    /** "Khóa luận (mục tiêu: Ra trường)". */
    private String project(Long id) {
        ProjectResponse project = projectService.get(id);
        return oneLine(project.name()) + goalService.list().stream()
                .filter(goal -> goal.id().equals(project.goalId()))
                .map(goal -> " (mục tiêu: " + oneLine(goal.name()) + ")")
                .findFirst()
                .orElse("");
    }

    /** Moi viec cap tren cung kem cac viec con dang mo cua no thanh mot cum; han gan truoc. */
    private static List<Block> openTasks(List<TodayTaskResponse> open, TaskFacts facts) {
        Map<Long, List<TodayTaskResponse>> children = open.stream()
                .filter(item -> item.task().parentTaskId() != null)
                .collect(Collectors.groupingBy(item -> item.task().parentTaskId()));
        return open.stream()
                .filter(item -> item.task().parentTaskId() == null)
                .map(item -> {
                    List<TodayTaskResponse> group = new ArrayList<>(List.of(item));
                    group.addAll(children.getOrDefault(item.task().id(), List.of()));
                    List<String> lines = group.stream()
                            .flatMap(member -> taskLines(member, member == item ? "" : "  ", false, facts).stream())
                            .toList();
                    return new Block(rank(group, facts.today().plusDays(SOON_DAYS)), lines, group.size());
                })
                .toList();
    }

    private static Rank rank(List<TodayTaskResponse> group, LocalDate soon) {
        if (group.stream().anyMatch(TodayTaskResponse::overdue)) {
            return Rank.OVERDUE;
        }
        if (group.stream().map(TodayTaskResponse::effectiveDueDate).filter(Objects::nonNull)
                .anyMatch(due -> !due.isAfter(soon))) {
            return Rank.DUE_SOON;
        }
        return group.stream().anyMatch(item -> item.task().status() == TaskStatus.IN_PROGRESS)
                ? Rank.IN_PROGRESS
                : Rank.OPEN_LATER;
    }

    /** Chi viec la, nhu cac so dem o trang Thong ke (S4). */
    private static List<Block> finishedTasks(List<TodayTaskResponse> tasks, Instant from, TaskFacts facts) {
        return tasks.stream()
                .filter(item -> item.task().status() == TaskStatus.DONE && !item.task().hasEligibleSubtasks())
                .filter(item -> !item.task().completedAt().isBefore(from))
                .sorted(Comparator.comparing((TodayTaskResponse item) -> item.task().completedAt()).reversed())
                .map(item -> new Block(Rank.FINISHED, taskLines(item, "", true, facts), 1))
                .toList();
    }

    private static List<String> taskLines(
            TodayTaskResponse item, String indent, boolean withParent, TaskFacts facts) {
        TaskResponse task = item.task();
        List<TaskRescheduleHistory> moved = facts.postponements().getOrDefault(task.id(), List.of());
        List<String> parts = new ArrayList<>(List.of(oneLine(task.title()), state(item)));
        if (item.effectiveDueDate() != null) {
            parts.add(due(item, facts.today()));
        }
        if (!moved.isEmpty()) {
            parts.add("đã dời " + moved.size() + " lần");
        }
        if (task.priority() != Priority.MEDIUM) {
            parts.add(task.priority() == Priority.HIGH ? "ưu tiên cao" : "ưu tiên thấp");
        }
        if (task.estimatedMinutes() != null) {
            parts.add("ước tính " + task.estimatedMinutes() + " phút");
        }
        if (task.actualMinutes() != null) {
            parts.add("thực tế " + task.actualMinutes() + " phút");
        }
        if (!task.tagIds().isEmpty()) {
            parts.add("nhãn: " + task.tagIds().stream()
                    .map(facts.tags()::get).filter(Objects::nonNull).collect(Collectors.joining(", ")));
        }
        if (task.blocked()) {
            parts.add("phải chờ: " + oneLine(task.blockedByTitle()));
        }
        if (withParent && item.parentTitle() != null) {
            parts.add("thuộc việc: " + oneLine(item.parentTitle()));
        }
        if (facts.asked().projectId() == null && indent.isEmpty()) {
            parts.add("dự án: " + (task.projectId() == null
                    ? "chưa xếp"
                    : oneLine(facts.projects().get(task.projectId()).name())));
        }
        List<String> lines = new ArrayList<>(List.of(indent + "- " + String.join(" | ", parts)));
        if (facts.asked().taskDescriptions() && hasText(task.description())) {
            lines.add(indent + "  (mô tả: " + detail(task.description()) + ")");
        }
        if (facts.asked().rescheduleReasons()) {
            String reasons = moved.stream()
                    .map(TaskRescheduleHistory::getReason)
                    .filter(ClaudeContext::hasText)
                    .map(ClaudeContext::oneLine)
                    .collect(Collectors.joining("; "));
            if (!reasons.isEmpty()) {
                lines.add(indent + "  (lý do dời hạn: " + reasons + ")");
            }
        }
        return lines;
    }

    private static String state(TodayTaskResponse item) {
        return switch (item.task().status()) {
            case TODO -> "chưa làm";
            case IN_PROGRESS -> "đang làm " + item.task().progress() + "%";
            case CANCELLED -> "đã hủy";
            case DONE -> item.effectiveDueAt() == null
                    ? "xong"
                    : DashboardRules.onTime(item.task().completedAt(), item.effectiveDueAt())
                            ? "xong đúng hạn"
                            : "xong trễ";
        };
    }

    private static String due(TodayTaskResponse item, LocalDate today) {
        return "hạn " + shortDate(item.effectiveDueDate(), today)
                + (END_OF_DAY.equals(item.effectiveDueTime()) ? "" : " " + WorkText.time(item.effectiveDueTime()))
                + (item.overdue() ? " QUÁ HẠN" : "")
                + (item.dueSource() == DueSource.PARENT ? " (theo việc cha)" : "");
    }

    /** Cac lan doi han that su cua tung viec (S5), cu truoc. */
    private Map<Long, List<TaskRescheduleHistory>> postponements(ZoneId zone) {
        return reschedules.findAll(Sort.by("createdAt", "id")).stream()
                .filter(row -> DashboardRules.isPostponement(new DashboardRules.RescheduleRow(
                        row.getTaskId(), row.getOldDueAt(), row.getNewDueAt(), row.getCreatedAt()), zone))
                .collect(Collectors.groupingBy(TaskRescheduleHistory::getTaskId));
    }

    // ---- Lich ----

    /** Lich di toi han xa nhat cua cac viec duoc gui. */
    private static LocalDate calendarEnd(List<TodayTaskResponse> open, LocalDate today) {
        LocalDate soonest = today.plusDays(SOON_DAYS);
        LocalDate latest = today.plusDays(CALENDAR_DAYS);
        return open.stream()
                .map(TodayTaskResponse::effectiveDueDate)
                .filter(Objects::nonNull)
                .map(due -> due.isAfter(latest) ? latest : due)
                .filter(due -> due.isAfter(soonest))
                .max(Comparator.naturalOrder())
                .orElse(soonest);
    }

    /** Lich cua moi Project, vi gio ban nao cung anh huong ke hoach. Su kien nhieu ngay chi ghi mot dong. */
    private List<Block> events(LocalDate until, boolean withDetails, LocalDate today) {
        return eventService.agenda(today, until).days().stream()
                .flatMap(day -> day.items().stream())
                .map(item -> item.event())
                .distinct()
                .map(event -> new Block(
                        event.startDate().isAfter(today.plusDays(SOON_DAYS)) ? Rank.EVENT_LATER : Rank.EVENT_SOON,
                        List.of(event(event, withDetails, today)), 1))
                .toList();
    }

    /** Vi du: "- T5 17/12 08:30–17:30: Ca thực tập", "- T6 25/12 đến CN 27/12, cả ngày: Vy lên chơi". */
    private static String event(EventResponse event, boolean withDetails, LocalDate today) {
        String start = shortDate(event.startDate(), today);
        String end = shortDate(event.endDate(), today);
        boolean oneDay = event.startDate().equals(event.endDate());
        String time;
        if (event.allDay()) {
            time = (oneDay ? start : start + " đến " + end) + ", cả ngày";
        } else if (oneDay && event.startTime().equals(event.endTime())) {
            time = start + " " + WorkText.time(event.startTime());
        } else {
            time = start + " " + WorkText.time(event.startTime()) + "–" + (oneDay ? "" : end + " ")
                    + WorkText.time(event.endTime());
        }
        List<String> details = new ArrayList<>();
        if (withDetails && hasText(event.location())) {
            details.add("địa điểm: " + detail(event.location()));
        }
        if (withDetails && hasText(event.description())) {
            details.add("mô tả: " + detail(event.description()));
        }
        return "- " + time + ": " + oneLine(event.title())
                + (details.isEmpty() ? "" : " (" + String.join("; ", details) + ")");
    }

    // ---- Memory ----

    private List<Block> memories(List<Long> chosen) {
        return memoryService.list().stream()
                .filter(memory -> chosen.contains(memory.id()))
                .map(memory -> new Block(Rank.MEMORY, List.of("- " + oneLine(memory.content())), 1))
                .toList();
    }

    // ---- Dung chung ----

    /** "T6 18/12"; ngay xa hom nay thi them nam. */
    private static String shortDate(LocalDate date, LocalDate today) {
        int weekday = date.getDayOfWeek().getValue();
        return (weekday == 7 ? "CN" : "T" + (weekday + 1)) + " " + date.getDayOfMonth() + "/" + date.getMonthValue()
                + (Math.abs(ChronoUnit.DAYS.between(today, date)) > YEAR_AFTER_DAYS ? "/" + date.getYear() : "");
    }

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }

    private static String detail(String text) {
        String line = oneLine(text);
        return line.length() <= MAX_DETAIL ? line : line.substring(0, MAX_DETAIL) + "…";
    }

    /** Moi muc phai nam tron mot dong thi bo mot dong la bo het muc do. */
    private static String oneLine(String text) {
        return text.strip().replaceAll("\\s+", " ");
    }
}
