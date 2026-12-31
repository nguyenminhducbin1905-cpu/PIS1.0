package dh13c4.minhduc.backend.suggestion;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SuggestionRepository extends JpaRepository<Suggestion, Long> {

    boolean existsBySuggestedOn(LocalDate day);

    /** De xuat cua mot ngay, theo thu tu da chon (P5). */
    List<Suggestion> findBySuggestedOnOrderById(LocalDate day);

    /** De xuat cung che do sau mot ngay, de biet tinh huong nao con dang nghi (P6). */
    List<Suggestion> findByModeAndSuggestedOnAfter(SuggestionMode mode, LocalDate day);
}
