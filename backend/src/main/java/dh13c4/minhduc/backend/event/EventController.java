package dh13c4.minhduc.backend.event;

import dh13c4.minhduc.backend.today.AgendaTasks;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final AgendaTasks agendaTasks;

    public EventController(EventService eventService, AgendaTasks agendaTasks) {
        this.eventService = eventService;
        this.agendaTasks = agendaTasks;
    }

    /** Loc tuy chon theo taskId hoac projectId; dung de dem su kien truoc khi xoa task, Project. */
    @GetMapping
    public List<EventResponse> list(
            @RequestParam(required = false) Long taskId, @RequestParam(required = false) Long projectId) {
        return eventService.list(taskId, projectId);
    }

    /**
     * Agenda theo ngay; from, to (YYYY-MM-DD) bao gom, theo mui gio tai khoan; bo trong thi hom nay den 30 ngay sau.
     * Moi ngay gom su kien (E6) va task co han trong ngay (T11).
     */
    @GetMapping("/agenda")
    public AgendaResponse agenda(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return agendaTasks.withDueTasks(eventService.agenda(from, to));
    }

    @GetMapping("/{id}")
    public EventResponse get(@PathVariable Long id) {
        return eventService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventRequest request) {
        return eventService.create(request);
    }

    @PutMapping("/{id}")
    public EventResponse update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        return eventService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        eventService.delete(id);
    }
}
