package dh13c4.minhduc.backend.ai;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cac nut Luu, Huy va chon muc duoi ban nhap thay doi tren trang Tro ly (SRS TG9). */
@RestController
@RequestMapping("/api/ai/changes")
public class ChangeController {

    private final ChangeDrafts drafts;

    public ChangeController(ChangeDrafts drafts) {
        this.drafts = drafts;
    }

    @PostMapping("/{id}")
    public AnswerResponse press(@PathVariable String id, @Valid @RequestBody ChangePressRequest request) {
        return drafts.press(id, request.action());
    }
}
