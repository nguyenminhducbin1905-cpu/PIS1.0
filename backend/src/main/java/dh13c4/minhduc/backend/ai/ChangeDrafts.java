package dh13c4.minhduc.backend.ai;

import static dh13c4.minhduc.backend.common.VietnameseText.stripMarks;

import dh13c4.minhduc.backend.ai.ChangeChoice.Action;
import dh13c4.minhduc.backend.ai.ChangeRequest.Kind;
import dh13c4.minhduc.backend.ai.ChangeRequest.Nudge;
import dh13c4.minhduc.backend.ai.ChangeRequest.Target;
import dh13c4.minhduc.backend.ai.WhenReader.When;
import dh13c4.minhduc.backend.event.EventRequest;
import dh13c4.minhduc.backend.event.EventResponse;
import dh13c4.minhduc.backend.event.EventService;
import dh13c4.minhduc.backend.event.EventTimes;
import dh13c4.minhduc.backend.reminder.ReminderRequest;
import dh13c4.minhduc.backend.reminder.ReminderRules;
import dh13c4.minhduc.backend.reminder.ReminderResponse;
import dh13c4.minhduc.backend.reminder.ReminderService;
import dh13c4.minhduc.backend.reminder.ReminderStatus;
import dh13c4.minhduc.backend.task.TaskCreateRequest;
import dh13c4.minhduc.backend.task.TaskResponse;
import dh13c4.minhduc.backend.task.TaskService;
import dh13c4.minhduc.backend.task.TaskUpdateRequest;
import dh13c4.minhduc.backend.today.WorkText;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * Them, doi gio va dan qua tin nhan (SRS TG9): doc cau nho, soan ban nhap cho chu xem, va chi ghi vao so khi chu bam
 * Luu. Moi thay doi di qua dung service cua web nen cung luat (lich su doi han, doi nhac theo).
 *
 * <p>Ban nhap nam trong bo nho, giu {@link #KEEP}: khoi dong lai thi mat, chu chi viec nhan lai. Ten ban nhap la ma
 * ngau nhien, nen nut cu tu truoc khi khoi dong lai khong the tro nham sang ban moi. Luong goi phai dang dang nhap.
 */
@Service
public class ChangeDrafts {

    static final Duration KEEP = Duration.ofMinutes(15);
    static final String GONE = "Bản này không còn: đã để quá 15 phút, hoặc PIS vừa khởi động lại. Tôi chưa ghi gì, cậu"
            + " nhắn lại giúp tôi.";
    private static final int MOST_MATCHES = 5;
    private static final LocalTime END_OF_DAY = LocalTime.of(23, 59);
    private static final String CHANGED = "Tôi chưa ghi gì: mục này đã đổi hoặc đã xóa từ lúc tôi soạn, hoặc giờ nhắc"
            + " vừa qua. Cậu nhắn lại giúp tôi.";

    /** Mot lan ghi, chay trong mot transaction. */
    private interface Write {
        void run();
    }

    /** @param answer ban nhap; sau khi bam Luu hay Huy thi la cau ket, de bam lai lan nua van ra cung mot cau */
    private record Draft(AnswerResponse answer, Write write, Instant until) {

        Draft closed(String text) {
            return new Draft(AnswerResponse.withoutAi(text), null, until);
        }
    }

    /** Muc chu noi toi: dung mot trong hai. */
    private record Item(EventResponse event, TaskResponse task) {

        String title() {
            return event != null ? event.title() : task.title();
        }

        String note() {
            return event != null ? event.reminderNote() : task.reminderNote();
        }
    }

    /** Ngay gio cua mot su kien. */
    private record Slot(boolean allDay, LocalDateTime start, LocalDateTime end) {
    }

    private final EventService events;
    private final TaskService tasks;
    private final ReminderService reminders;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;
    private final TransactionTemplate transaction;
    private final Map<String, Draft> drafts = new LinkedHashMap<>();

    public ChangeDrafts(
            EventService events,
            TaskService tasks,
            ReminderService reminders,
            AccountTimeZone accountTimeZone,
            Clock clock,
            PlatformTransactionManager transactions) {
        this.events = events;
        this.tasks = tasks;
        this.reminders = reminders;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactions);
    }

    /** Ban nhap, hoac cau hoi lai khi con thieu; rong khi cau nay khong phai nho ghi so. */
    Optional<AnswerResponse> answer(String message) {
        try {
            return ChangeRequest.of(message, now().toLocalDate())
                    .flatMap(request -> request.kind() == Kind.ADD ? Optional.of(add(request)) : change(request));
        } catch (Unclear unclear) {
            return Optional.of(AnswerResponse.withoutAi(unclear.getMessage()));
        }
    }

    /** Chu bam mot nut. Khoa ca ham: bam Luu hai lan lien van chi ghi mot lan. */
    public synchronized AnswerResponse press(String id, Action action) {
        forgetOld();
        Draft draft = drafts.get(id);
        if (draft == null) {
            return AnswerResponse.withoutAi(GONE);
        }
        if (draft.write() == null || action == Action.PICK) {
            return draft.answer();
        }
        Draft closed;
        if (action == Action.CANCEL) {
            closed = draft.closed("Đã hủy, tôi chưa ghi gì.");
        } else {
            try {
                transaction.executeWithoutResult(status -> draft.write().run());
                // Bo dong dau "Tôi sẽ ...", giu phan noi ro da ghi gi.
                closed = draft.closed("Đã lưu." + draft.answer().text().substring(draft.answer().text().indexOf('\n')));
            } catch (Unclear | ResponseStatusException | WorkTransitionException refused) {
                closed = draft.closed(CHANGED);
            }
        }
        drafts.put(id, closed);
        return closed.answer();
    }

    // ---- Them ----

    private AnswerResponse add(ChangeRequest request) {
        return request.target() == Target.EVENT ? addEvent(request) : addTask(request);
    }

    private AnswerResponse addEvent(ChangeRequest request) {
        When when = request.when();
        if (when.from() == null) {
            throw new Unclear("Lịch này vào ngày nào? Cậu nhắn lại cả câu, thêm ngày giúp tôi, ví dụ: thứ Ba, 29/12.");
        }
        if (when.start() == null && !when.allDay() && !when.manyDays()) {
            throw new Unclear("Lịch này lúc mấy giờ? Cậu nhắn lại cả câu, thêm giờ, hoặc ghi \"cả ngày\".");
        }
        if (when.start() != null && when.manyDays()) {
            throw new Unclear("Tôi chưa ghi được lịch có giờ kéo dài nhiều ngày. Cậu thêm ở trang Lịch giúp tôi.");
        }
        Slot slot = when.start() == null
                ? new Slot(true, when.from().atStartOfDay(), when.to().atStartOfDay())
                : timed(when.from(), when.start(), when.end());
        LocalDateTime remindAt = remindAt(request.reminder(), slot.start(), slot.allDay());
        List<String> lines = lines("Tôi sẽ thêm vào lịch:", request.name(), slot(slot));
        if (remindAt == null) {
            // Su kien khong co nhac tu dong nhu task, nen noi ro de chu khong tuong la se duoc nhac.
            lines.add(WorkText.INDENT + "Chưa có giờ nhắc");
        }
        addReminder(lines, remindAt, slot.start());
        addNote(lines, request.note(), remindAt != null);
        addRepeated(lines, request);
        addPast(lines, slot);
        EventRequest event = event(request.name(), null, null, request.note(), null, null, slot);
        return draft(lines, () -> remind(new Item(events.create(event), null), remindAt));
    }

    private AnswerResponse addTask(ChangeRequest request) {
        LocalDateTime due = due(request.when(), null);
        LocalDateTime auto = autoReminder(due);
        LocalDateTime remindAt = besidesAuto(remindAt(request.reminder(), due, false), auto);
        List<String> lines = lines("Tôi sẽ thêm việc vào Inbox:", request.name(),
                due == null ? "Không có hạn" : "Hạn: " + moment(due));
        addReminder(lines, remindAt, due);
        addAutoReminder(lines, auto, due);
        addNote(lines, request.note(), remindAt != null || auto != null);
        addRepeated(lines, request);
        addPast(lines, due);
        TaskCreateRequest task = new TaskCreateRequest(null, null, null, request.name(), null, request.note(), null,
                null, null, instant(due), Set.of());
        return draft(lines, () -> remind(new Item(null, tasks.create(task)), remindAt));
    }

    // ---- Doi va dan muc da co ----

    private Optional<AnswerResponse> change(ChangeRequest request) {
        List<Item> found = find(request);
        if (found.isEmpty()) {
            return request.sure()
                    ? Optional.of(AnswerResponse.withoutAi("Tôi không thấy lịch sắp tới hay việc chưa xong nào khớp \""
                            + request.name() + "\". Cậu xem lại tên giúp tôi."))
                    : Optional.empty();
        }
        if (request.unclear() != null) {
            throw new Unclear(request.unclear());
        }
        if (found.size() == 1) {
            return Optional.of(draft(request, found.getFirst()));
        }
        if (found.size() > MOST_MATCHES) {
            throw new Unclear("Có " + found.size() + " mục khớp \"" + request.name()
                    + "\". Cậu ghi thêm ngày, ví dụ: " + request.name() + " thứ Ba.");
        }
        List<ChangeChoice> choices = new ArrayList<>();
        List<String> lines = new ArrayList<>(
                List.of("Có " + found.size() + " mục khớp \"" + request.name() + "\". Cậu chọn mục nào?"));
        for (Item item : found) {
            lines.add(WorkText.BULLET + item.title() + ", " + time(item));
            choices.add(new ChangeChoice(choices.size() + 1 + ". " + shortTime(item), Action.PICK,
                    draftOrReason(request, item)));
        }
        return Optional.of(AnswerResponse.change(String.join("\n", lines), choices));
    }

    private AnswerResponse draft(ChangeRequest request, Item item) {
        return request.kind() == Kind.NOTE ? note(request, item)
                : item.event() != null ? moveEvent(request, item) : moveTask(request, item);
    }

    /** Ma ban nhap cho mot muc trong danh sach chon. Muc khong doi duoc thi chon vao chi thay ly do. */
    private String draftOrReason(ChangeRequest request, Item item) {
        try {
            return draft(request, item).choices().getFirst().draftId();
        } catch (Unclear unclear) {
            return keep(AnswerResponse.withoutAi(item.title() + ": " + unclear.getMessage()), null);
        }
    }

    private AnswerResponse moveEvent(ChangeRequest request, Item item) {
        EventResponse old = item.event();
        Slot before = slotOf(old);
        Slot after = moved(before, request.when());
        if (after.equals(before) && request.note() == null && request.reminder() == null) {
            throw new Unclear("Lịch này vốn đã đúng lúc đó rồi.");
        }
        LocalDateTime remindAt = remindAt(request.reminder(), after.start(), after.allDay());
        boolean reminded = pending(item);
        List<String> lines = lines("Tôi sẽ đổi lịch:", old.title(), "Từ: " + slot(before));
        lines.add(WorkText.INDENT + "Thành: " + slot(after));
        if (reminded && !after.start().equals(before.start())) {
            lines.add(WorkText.INDENT + "Giờ nhắc đã đặt dời theo");
        }
        addReminder(lines, remindAt, after.start());
        String note = joined(old.reminderNote(), request.note());
        addNote(lines, request.note() == null ? null : note, reminded || remindAt != null);
        addPast(lines, after);
        return draft(lines, () -> {
            requireUnchanged(item);
            events.update(old.id(), event(old.title(), old.description(), old.location(), note,
                    old.projectId(), old.taskId(), after));
            remind(item, remindAt);
        });
    }

    private AnswerResponse moveTask(ChangeRequest request, Item item) {
        TaskResponse old = item.task();
        LocalDateTime before = dueOf(old);
        LocalDateTime due = due(request.when(), before);
        if (due.equals(before) && request.note() == null && request.reminder() == null) {
            throw new Unclear("Việc này vốn đã có hạn đúng lúc đó rồi.");
        }
        LocalDateTime auto = autoReminder(due);
        LocalDateTime remindAt = besidesAuto(remindAt(request.reminder(), due, false), auto);
        List<String> lines = lines("Tôi sẽ đổi hạn:", old.title(),
                "Từ: " + (before == null ? "không có hạn" : moment(before)));
        lines.add(WorkText.INDENT + "Thành: " + moment(due));
        addReminder(lines, remindAt, due);
        addAutoReminder(lines, auto, due);
        String note = joined(old.reminderNote(), request.note());
        addNote(lines, request.note() == null ? null : note, remindAt != null || auto != null || pending(item));
        addPast(lines, due);
        return draft(lines, () -> {
            requireUnchanged(item);
            tasks.reschedule(old.id(), instant(due), null);
            if (request.note() != null) {
                tasks.update(old.id(), withNote(old, note));
            }
            remind(item, remindAt);
        });
    }

    private AnswerResponse note(ChangeRequest request, Item item) {
        String note = joined(item.note(), request.note());
        LocalDateTime start = item.event() != null ? slotOf(item.event()).start() : dueOf(item.task());
        LocalDateTime remindAt =
                remindAt(request.reminder(), start, item.event() != null && item.event().allDay());
        List<String> lines = lines("Tôi sẽ ghi lời dặn:", item.title(), time(item));
        addReminder(lines, remindAt, start);
        addNote(lines, note, remindAt != null || pending(item));
        return draft(lines, () -> {
            requireUnchanged(item);
            if (item.event() != null) {
                EventResponse old = item.event();
                events.update(old.id(), event(old.title(), old.description(), old.location(), note, old.projectId(),
                        old.taskId(), slotOf(old)));
            } else {
                tasks.update(item.task().id(), withNote(item.task(), note));
            }
            remind(item, remindAt);
        });
    }

    /** Muc da doi tu luc soan thi khong ghi de len: chu da xem mot ban khac. Da xoa thi service tu bao loi. */
    private void requireUnchanged(Item item) {
        boolean same = item.event() != null
                ? events.get(item.event().id()).equals(item.event())
                : tasks.get(item.task().id()).equals(item.task());
        if (!same) {
            throw new Unclear(CHANGED);
        }
    }

    private void remind(Item item, LocalDateTime at) {
        if (at == null) {
            return;
        }
        ReminderRequest reminder = new ReminderRequest(at.toLocalDate(), at.toLocalTime());
        if (item.event() != null) {
            reminders.createForEvent(item.event().id(), reminder);
        } else {
            reminders.createForTask(item.task().id(), reminder);
        }
    }

    // ---- Tim muc ----

    /** Lich chua qua (hoac dung ngay chu noi) va viec chua xong; ten muc phai co moi chu trong ten chu noi. */
    private List<Item> find(ChangeRequest request) {
        When filter = request.filter();
        LocalDate today = now().toLocalDate();
        Stream<Item> dated = request.target() == Target.TASK ? Stream.of() : events.list(null, null).stream()
                .filter(event -> filter.from() == null
                        ? !event.endDate().isBefore(today)
                        : !event.endDate().isBefore(filter.from()) && !event.startDate().isAfter(filter.to()))
                .filter(event -> filter.start() == null || filter.start().equals(event.startTime()))
                .map(event -> new Item(event, null));
        Stream<Item> due = request.target() == Target.EVENT ? Stream.of() : open().stream()
                .filter(task -> filter.from() == null || task.dueLocalDate() != null
                        && !task.dueLocalDate().isBefore(filter.from()) && !task.dueLocalDate().isAfter(filter.to()))
                .filter(task -> filter.start() == null
                        || task.dueAt() != null && dueOf(task).toLocalTime().equals(filter.start()))
                .map(task -> new Item(null, task));
        Set<String> wanted = nameWords(request.name());
        List<Item> found = Stream.concat(dated, due)
                .filter(item -> nameWords(item.title()).containsAll(wanted)).toList();
        List<Item> exact = found.stream()
                .filter(item -> stripMarks(item.title()).strip().equals(stripMarks(request.name()).strip())).toList();
        return exact.isEmpty() ? found : exact;
    }

    private List<TaskResponse> open() {
        return tasks.list(null, false, null, null).stream()
                .filter(task -> task.status().isOpen())
                .sorted(Comparator.comparing(TaskResponse::dueAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private static Set<String> nameWords(String name) {
        return Arrays.stream(stripMarks(name).split("[^\\p{L}\\p{N}]+")).filter(word -> !word.isEmpty())
                .collect(Collectors.toCollection(HashSet::new));
    }

    // ---- Ngay gio ----

    private LocalDateTime now() {
        return LocalDateTime.now(clock.withZone(zone()));
    }

    private ZoneId zone() {
        return accountTimeZone.current();
    }

    private Instant instant(LocalDateTime local) {
        return local == null ? null : EventTimes.toInstant(local.toLocalDate(), local.toLocalTime(), zone());
    }

    private LocalDateTime dueOf(TaskResponse task) {
        return task.dueAt() == null ? null : EventTimes.toLocalDateTime(task.dueAt(), zone());
    }

    private static Slot slotOf(EventResponse event) {
        return event.allDay()
                ? new Slot(true, event.startDate().atStartOfDay(), event.endDate().atStartOfDay())
                : new Slot(false, event.startDate().atTime(event.startTime()), event.endDate().atTime(event.endTime()));
    }

    /** Khong noi gio ket thuc thi dai 0 phut, trang Lich chi hien gio bat dau: khong bia ra gio ket thuc. */
    private static Slot timed(LocalDate day, LocalTime start, LocalTime end) {
        LocalDateTime from = day.atTime(start);
        if (end == null) {
            return new Slot(false, from, from);
        }
        return new Slot(false, from, (end.isBefore(start) ? day.plusDays(1) : day).atTime(end));
    }

    /** Phan chu khong noi toi thi giu: chi noi ngay thi giu gio, chi noi gio thi giu ngay va do dai. */
    private static Slot moved(Slot old, When when) {
        if (when.allDay() || when.manyDays() && when.start() == null) {
            LocalDate from = when.from() == null ? old.start().toLocalDate() : when.from();
            return new Slot(true, from.atStartOfDay(), (when.to() == null ? from : when.to()).atStartOfDay());
        }
        if (when.manyDays()) {
            throw new Unclear("Tôi chưa dời được sang lịch có giờ kéo dài nhiều ngày. Cậu sửa ở trang Lịch giúp tôi.");
        }
        LocalDate day = when.from() == null ? old.start().toLocalDate() : when.from();
        if (when.start() == null) {
            LocalDateTime start = day.atTime(old.start().toLocalTime());
            return new Slot(old.allDay(), start, start.plus(Duration.between(old.start(), old.end())));
        }
        if (when.end() != null || old.allDay()) {
            return timed(day, when.start(), when.end());
        }
        LocalDateTime start = day.atTime(when.start());
        return new Slot(false, start, start.plus(Duration.between(old.start(), old.end())));
    }

    /** Han cua task; chi noi ngay thi giu gio cu, chua co gio cu thi cuoi ngay. old null: chua co han. */
    private LocalDateTime due(When when, LocalDateTime old) {
        if (when.manyDays() || when.end() != null) {
            throw new Unclear("Việc thì chỉ có một hạn. Cậu ghi một ngày, một giờ giúp tôi.");
        }
        if (when.from() == null && (when.start() != null || when.allDay()) && old == null) {
            throw new Unclear("Hạn vào ngày nào? Cậu nhắn lại cả câu, thêm ngày giúp tôi.");
        }
        if (when.isEmpty()) {
            return old;
        }
        LocalDate day = when.from() == null ? old.toLocalDate() : when.from();
        LocalTime time = when.start() != null ? when.start()
                : old == null || when.allDay() ? END_OF_DAY : old.toLocalTime();
        return day.atTime(time);
    }

    // ---- Nhac ----

    /** @param start gio bat dau, hoac han; null khi task khong co han */
    private LocalDateTime remindAt(Nudge reminder, LocalDateTime start, boolean allDay) {
        if (reminder == null) {
            return null;
        }
        LocalDateTime at;
        if (reminder.at() != null) {
            LocalDate sameDay = start == null ? null : start.toLocalDate();
            LocalDate day = reminder.at().from() != null ? reminder.at().from() : sameDay;
            if (day == null || reminder.at().manyDays()) {
                throw new Unclear("Nhắc vào ngày nào? Ví dụ: nhắc lúc 14h thứ Ba.");
            }
            at = day.atTime(reminder.at().start());
        } else if (start == null) {
            throw new Unclear("Việc chưa có hạn thì tôi không biết nhắc trước lúc nào. Cậu ghi hạn, hoặc: nhắc lúc 14h"
                    + " thứ Ba.");
        } else if (allDay) {
            throw new Unclear("Lịch cả ngày thì cậu ghi luôn giờ nhắc giúp tôi, ví dụ: nhắc lúc 7h.");
        } else {
            at = start.minus(reminder.before());
        }
        if (!at.isAfter(now())) {
            throw new Unclear("Giờ nhắc " + moment(at) + " đã qua. Cậu nhắn lại với giờ nhắc khác giúp tôi.");
        }
        return at;
    }

    /** Trung gio voi nhac tu dong thi thoi: nhac hai lan cung luc la thua. */
    private static LocalDateTime besidesAuto(LocalDateTime wanted, LocalDateTime auto) {
        return wanted != null && wanted.equals(auto) ? null : wanted;
    }

    /** Nhac may chu tu tao truoc han (R12), de chu biet da co san. */
    private LocalDateTime autoReminder(LocalDateTime due) {
        return due == null ? null : ReminderRules.autoRemindAt(instant(due), clock.instant())
                .map(at -> EventTimes.toLocalDateTime(at, zone())).orElse(null);
    }

    private boolean pending(Item item) {
        List<ReminderResponse> all = item.event() != null
                ? reminders.listForEvent(item.event().id())
                : reminders.listForTask(item.task().id(), false);
        return all.stream().anyMatch(reminder -> reminder.status() == ReminderStatus.PENDING);
    }

    // ---- Viet thanh chu ----

    private static List<String> lines(String heading, String title, String time) {
        return new ArrayList<>(List.of(heading, WorkText.BULLET + title, WorkText.INDENT + time));
    }

    private static void addReminder(List<String> lines, LocalDateTime at, LocalDateTime start) {
        if (at != null) {
            lines.add(WorkText.INDENT + "Nhắc: " + near(at, start));
        }
    }

    private static void addAutoReminder(List<String> lines, LocalDateTime at, LocalDateTime due) {
        if (at != null) {
            lines.add(WorkText.INDENT + "Nhắc: " + near(at, due) + " (tự động, trước hạn 1 giờ)");
        }
    }

    private static void addNote(List<String> lines, String note, boolean reminded) {
        if (note == null) {
            return;
        }
        String[] rows = note.split("\\R");
        lines.add(WorkText.INDENT + "Lời dặn: " + rows[0]);
        Arrays.stream(rows).skip(1).forEach(row -> lines.add(WorkText.INDENT + WorkText.INDENT + row));
        if (!reminded) {
            lines.add("Mục này chưa có giờ nhắc nên lời dặn chưa được gửi. Muốn tôi nhắc, cậu nhắn lại và thêm"
                    + " \", nhắc trước 30 phút\".");
        }
    }

    private void addPast(List<String> lines, Slot slot) {
        if (slot.start().isBefore(slot.allDay() ? now().toLocalDate().atStartOfDay() : now())) {
            lines.add("Lưu ý: lúc này đã qua.");
        }
    }

    private void addPast(List<String> lines, LocalDateTime due) {
        if (due != null && due.isBefore(now())) {
            lines.add("Lưu ý: hạn này đã qua.");
        }
    }

    private static void addRepeated(List<String> lines, ChangeRequest request) {
        if (request.repeated()) {
            lines.add("Lưu ý: tôi chỉ ghi một lần này, chưa ghi được lịch lặp lại.");
        }
    }

    private static String near(LocalDateTime at, LocalDateTime start) {
        return start != null && at.toLocalDate().equals(start.toLocalDate())
                ? WorkText.time(at.toLocalTime()) : moment(at);
    }

    private static String moment(LocalDateTime at) {
        return WorkText.day(at.toLocalDate()) + ", " + WorkText.time(at.toLocalTime());
    }

    private static String slot(Slot slot) {
        LocalDate first = slot.start().toLocalDate();
        LocalDate last = slot.end().toLocalDate();
        if (slot.allDay()) {
            return first.equals(last)
                    ? WorkText.day(first) + ", cả ngày"
                    : WorkText.day(first) + " đến " + WorkText.day(last) + ", cả ngày";
        }
        if (slot.start().equals(slot.end())) {
            return moment(slot.start());
        }
        return first.equals(last)
                ? moment(slot.start()) + "–" + WorkText.time(slot.end().toLocalTime())
                : moment(slot.start()) + " đến " + moment(slot.end());
    }

    private String time(Item item) {
        if (item.event() != null) {
            return slot(slotOf(item.event()));
        }
        LocalDateTime due = dueOf(item.task());
        return due == null ? "việc không có hạn" : "hạn " + moment(due);
    }

    /** Chu tren nut chon: ngan, vi nut tren dien thoai hep. */
    private String shortTime(Item item) {
        LocalDateTime at = item.event() != null ? slotOf(item.event()).start() : dueOf(item.task());
        if (at == null) {
            return "không có hạn";
        }
        String day = WorkText.date(at.toLocalDate()).substring(0, 5);
        return item.event() != null && item.event().allDay() ? day : WorkText.time(at.toLocalTime()) + " " + day;
    }

    /** Da co loi dan thi noi them dong moi, khong ghi de: "dặn họp nhóm: mang thêm sạc". */
    private static String joined(String old, String added) {
        if (old == null || added == null) {
            return added == null ? old : added;
        }
        String all = old + "\n" + added;
        if (all.length() > ChangeRequest.MAX_NOTE) {
            throw new Unclear("Lời dặn cũ và mới cộng lại dài quá " + ChangeRequest.MAX_NOTE
                    + " ký tự. Cậu sửa trên web giúp tôi.");
        }
        return all;
    }

    // ---- Ban nhap ----

    private static EventRequest event(
            String title, String description, String place, String note, Long projectId, Long taskId, Slot slot) {
        return new EventRequest(title, description, place, note, projectId, taskId, slot.allDay(),
                slot.start().toLocalDate(), slot.end().toLocalDate(),
                slot.allDay() ? null : slot.start().toLocalTime(), slot.allDay() ? null : slot.end().toLocalTime());
    }

    private static TaskUpdateRequest withNote(TaskResponse task, String note) {
        return new TaskUpdateRequest(task.projectId(), task.parentTaskId(), task.blockedByTaskId(), task.title(),
                task.description(), note, task.priority(), task.estimatedMinutes(), task.actualMinutes(),
                Set.copyOf(task.tagIds()));
    }

    private AnswerResponse draft(List<String> lines, Write write) {
        String id = UUID.randomUUID().toString();
        AnswerResponse answer = AnswerResponse.change(String.join("\n", lines), List.of(
                new ChangeChoice("Lưu", Action.SAVE, id), new ChangeChoice("Hủy", Action.CANCEL, id)));
        keep(id, answer, write);
        return answer;
    }

    /** Cau noi ro vi sao khong doi duoc: khong co nut, khong co gi de ghi. */
    private String keep(AnswerResponse reason, Write nothing) {
        String id = UUID.randomUUID().toString();
        keep(id, reason, nothing);
        return id;
    }

    private synchronized void keep(String id, AnswerResponse answer, Write write) {
        forgetOld();
        drafts.put(id, new Draft(answer, write, clock.instant().plus(KEEP)));
    }

    private void forgetOld() {
        Instant now = clock.instant();
        drafts.values().removeIf(draft -> !draft.until().isAfter(now));
    }
}
