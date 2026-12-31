package dh13c4.minhduc.backend.suggestion;

import dh13c4.minhduc.backend.user.AccountTimeZone;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Khung "PIS định nhắc" tren trang Hom nay (SRS P7): xem de xuat cua hom nay va cham tung cai. */
@Service
public class SuggestionService {

    private final SuggestionRepository suggestions;
    private final SuggestionSettings settings;
    private final AccountTimeZone accountTimeZone;
    private final Clock clock;

    public SuggestionService(
            SuggestionRepository suggestions,
            SuggestionSettings settings,
            AccountTimeZone accountTimeZone,
            Clock clock) {
        this.suggestions = suggestions;
        this.settings = settings;
        this.accountTimeZone = accountTimeZone;
        this.clock = clock;
    }

    /** De xuat cua hom nay, theo thu tu da chon; dang tat thi rong. */
    @Transactional(readOnly = true)
    public List<SuggestionResponse> today() {
        if (settings.mode() == SuggestionMode.OFF) {
            return List.of();
        }
        return suggestions.findBySuggestedOnOrderById(currentDay()).stream().map(SuggestionResponse::from).toList();
    }

    /** Bam mot nut, hoac bam nut kia khi bam nham; chi trong ngay (P6, P7). Chi ghi diem, khong doi viec nao. */
    @Transactional
    public SuggestionResponse answer(Long id, SuggestionAnswer answer) {
        Suggestion suggestion = suggestions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay de xuat " + id));
        if (!suggestion.getSuggestedOn().equals(currentDay())) {
            throw new WorkTransitionException("De xuat " + id + " cua ngay khac, da het hieu luc");
        }
        suggestion.setAnswer(answer);
        suggestion.setAnsweredAt(clock.instant());
        return SuggestionResponse.from(suggestions.save(suggestion));
    }

    private LocalDate currentDay() {
        return LocalDate.now(clock.withZone(accountTimeZone.current()));
    }
}
