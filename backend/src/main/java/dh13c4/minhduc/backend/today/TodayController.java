package dh13c4.minhduc.backend.today;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Trang Hom nay (SRS T1): chi doc. Thao tac tren trang dung lai API task co san. */
@RestController
@RequestMapping("/api/today")
public class TodayController {

    private final TodayService todayService;

    public TodayController(TodayService todayService) {
        this.todayService = todayService;
    }

    @GetMapping
    public TodayResponse today() {
        return todayService.today();
    }
}
