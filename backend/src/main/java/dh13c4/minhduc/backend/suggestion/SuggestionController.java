package dh13c4.minhduc.backend.suggestion;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** De xuat chu dong cua hom nay (SRS P7). */
@RestController
@RequestMapping("/api/suggestions")
public class SuggestionController {

    private final SuggestionService suggestionService;

    public SuggestionController(SuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping
    public List<SuggestionResponse> suggestions() {
        return suggestionService.today();
    }

    @PostMapping("/{id}/answer")
    public SuggestionResponse answer(@PathVariable Long id, @Valid @RequestBody SuggestionAnswerRequest request) {
        return suggestionService.answer(id, request.answer());
    }
}
