package dh13c4.minhduc.backend.ai;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Nut Hoi Claude (SRS H9). Dang tat, ban xem truoc qua cu, hay het luot trong ngay thi 409 kem ma (ConflictCode). */
@RestController
@RequestMapping("/api/ai/claude-requests")
public class ClaudeController {

    private final ClaudeService claudeService;

    public ClaudeController(ClaudeService claudeService) {
        this.claudeService = claudeService;
    }

    @GetMapping
    public ClaudeHistoryResponse history() {
        return claudeService.history();
    }

    @GetMapping("/{id}")
    public ClaudeRequestResponse get(@PathVariable Long id) {
        return claudeService.get(id);
    }

    /** Tao ban xem truoc; chua goi Claude. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClaudePreviewResponse preview(@Valid @RequestBody ClaudePreviewRequest request) {
        return claudeService.preview(request);
    }

    /** Chu dong y: bat dau gui roi tra ve ngay; cau tra loi xem bang GET /{id}. */
    @PostMapping("/{id}/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ClaudeRequestResponse send(@PathVariable Long id, @Valid @RequestBody ClaudeSendRequest request) {
        return claudeService.send(id, request.removedLines());
    }

    /** Huy ban xem truoc, hoac xoa mot lan da gui khoi PIS. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        claudeService.delete(id);
    }
}
