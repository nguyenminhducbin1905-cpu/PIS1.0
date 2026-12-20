package dh13c4.minhduc.backend.event;

import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.reminder.ReminderService;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.user.AccountTimeZone;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * CRUD su kien lich va agenda theo ngay. Moi phep quy doi gio dia phuong di qua {@link EventTimes} voi mui gio
 * tai khoan ({@link AccountTimeZone}), khong dung mui gio cua trinh duyet hay may chu (SRS E2).
 */
@Service
public class EventService {

    /** Mac dinh agenda: hom nay den 30 ngay sau (31 ngay). */
    private static final int DEFAULT_AGENDA_EXTRA_DAYS = 30;
    /** Toi da so ngay mot lan xem agenda (ca hai dau bao gom). */
    private static final int MAX_AGENDA_DAYS = 366;

    private final CalendarEventRepository events;
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final ReminderService reminders;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public EventService(
            CalendarEventRepository events,
            ProjectRepository projects,
            TaskRepository tasks,
            ReminderService reminders,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.events = events;
        this.projects = projects;
        this.tasks = tasks;
        this.reminders = reminders;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    // ---- Doc ----

    /** Loc theo taskId hoac projectId (dung de dem su kien truoc khi xoa task, Project); khong loc thi lay het. */
    @Transactional(readOnly = true)
    public List<EventResponse> list(Long taskId, Long projectId) {
        List<CalendarEvent> found;
        if (taskId != null) {
            found = events.findByTaskIdOrderByStartAtAscIdAsc(taskId);
        } else if (projectId != null) {
            found = events.findByProjectIdOrderByStartAtAscIdAsc(projectId);
        } else {
            found = events.findAllByOrderByStartAtAscIdAsc();
        }
        ZoneId zone = accountTimeZone.current();
        return found.stream().map(event -> EventResponse.from(event, zone)).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse get(Long id) {
        return EventResponse.from(find(id), accountTimeZone.current());
    }

    /**
     * Agenda tu from den to (bao gom, theo mui gio tai khoan). Bo trong ca hai thi tu hom nay den 30 ngay sau;
     * thieu mot dau thi lay 30 ngay ke tu dau con lai. to truoc from, hoac qua 366 ngay: 400 (SRS E6).
     */
    @Transactional(readOnly = true)
    public AgendaResponse agenda(LocalDate requestedFrom, LocalDate requestedTo) {
        ZoneId zone = accountTimeZone.current();
        LocalDate today = LocalDate.now(clock.withZone(zone));
        LocalDate from = requestedFrom;
        LocalDate to = requestedTo;
        if (from == null && to == null) {
            from = today;
            to = today.plusDays(DEFAULT_AGENDA_EXTRA_DAYS);
        } else if (from == null) {
            from = to.minusDays(DEFAULT_AGENDA_EXTRA_DAYS);
        } else if (to == null) {
            to = from.plusDays(DEFAULT_AGENDA_EXTRA_DAYS);
        }
        if (to.isBefore(from)) {
            throw badRequest("Ngay ket thuc cua khoang xem phai tu ngay bat dau tro di");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_AGENDA_DAYS) {
            throw badRequest("Khoang xem toi da " + MAX_AGENDA_DAYS + " ngay");
        }

        Instant rangeStart = EventTimes.startOfDay(from, zone);
        Instant rangeEnd = EventTimes.startOfDay(to.plusDays(1), zone);
        List<CalendarEvent> found = events.findOverlapping(rangeStart, rangeEnd);
        Map<Long, EventResponse> responses = found.stream()
                .collect(Collectors.toMap(CalendarEvent::getId, event -> EventResponse.from(event, zone)));
        List<EventTimes.Item> items = found.stream()
                .map(event -> new EventTimes.Item(event.getId(), event.isAllDay(), event.getStartAt(), event.getEndAt()))
                .toList();

        List<AgendaDayResponse> days = EventTimes.agenda(items, from, to, zone).stream()
                .map(day -> new AgendaDayResponse(
                        day.date(),
                        day.items().stream()
                                .map(item -> new AgendaItemResponse(
                                        responses.get(item.id()),
                                        item.startTime(),
                                        item.endTime(),
                                        item.continuesFromPreviousDay(),
                                        item.continuesToNextDay()))
                                .toList(),
                        // Han task (T11) do AgendaTasks dien o API agenda; trang Hom nay chi dung su kien.
                        List.of()))
                .toList();
        return new AgendaResponse(zone.getId(), today, from, to, days);
    }

    // ---- Tao, sua, xoa ----

    @Transactional
    public EventResponse create(EventRequest request) {
        ZoneId zone = accountTimeZone.current();
        CalendarEvent event = new CalendarEvent();
        apply(request, event, zone);
        return EventResponse.from(events.saveAndFlush(event), zone);
    }

    /** Sua su kien; doi gio bat dau hoac kieu (ca ngay, co gio) thi doi cac nhac PENDING cung transaction (R12). */
    @Transactional
    public EventResponse update(Long id, EventRequest request) {
        ZoneId zone = accountTimeZone.current();
        CalendarEvent event = find(id);
        Instant oldStartAt = event.getStartAt();
        boolean oldAllDay = event.isAllDay();
        apply(request, event, zone);
        CalendarEvent saved = events.saveAndFlush(event);
        reminders.shiftForEvent(saved.getId(), oldStartAt, oldAllDay, saved.getStartAt(), saved.isAllDay(), zone);
        return EventResponse.from(saved, zone);
    }

    @Transactional
    public void delete(Long id) {
        events.delete(find(id));
    }

    // ---- Ham phu ----

    /** Kiem tra va chep request vao su kien; kiem het truoc khi sua de loi thi khong de lai trang thai do dang. */
    private void apply(EventRequest request, CalendarEvent event, ZoneId zone) {
        EventTimes.Span span;
        try {
            span = EventTimes.toSpan(new EventTimes.LocalSpan(
                    request.allDay(), request.startDate(), request.endDate(), request.startTime(), request.endTime()),
                    zone);
        } catch (IllegalArgumentException invalid) {
            throw badRequest(invalid.getMessage());
        }
        Long projectId = resolveProject(request.projectId(), request.taskId());

        event.setTitle(request.title().strip());
        event.setDescription(request.description());
        event.setLocation(request.location());
        event.setProjectId(projectId);
        event.setTaskId(request.taskId());
        event.setAllDay(request.allDay());
        event.setStartAt(span.startAt());
        event.setEndAt(span.endAt());
    }

    /**
     * Luat SRS E4: co taskId ma projectId trong thi lay Project cua task (neu task co Project); gui ca hai ma khac
     * Project cua task thi 400. Task o Inbox thi khong rang buoc. Project, task phai ton tai (400).
     */
    private Long resolveProject(Long projectId, Long taskId) {
        if (taskId != null) {
            Task task = tasks.findById(taskId).orElseThrow(() -> badRequest("Task khong ton tai"));
            Long taskProjectId = task.getProjectId();
            if (projectId == null) {
                return taskProjectId;
            }
            if (taskProjectId != null && !taskProjectId.equals(projectId)) {
                throw badRequest("Project cua su kien khac Project cua task");
            }
        }
        if (projectId != null && !projects.existsById(projectId)) {
            throw badRequest("Project khong ton tai");
        }
        return projectId;
    }

    private CalendarEvent find(Long id) {
        return events.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay su kien " + id));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
