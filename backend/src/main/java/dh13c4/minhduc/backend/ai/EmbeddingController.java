package dh13c4.minhduc.backend.ai;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Vector cua phan tim theo nghia (SRS H5): xem da kip chua, va tao lai tu dau (BR-22). */
@RestController
@RequestMapping("/api/ai/embeddings")
public class EmbeddingController {

    private final PassageStore passages;
    private final EmbeddingSync sync;

    EmbeddingController(PassageStore passages, EmbeddingSync sync) {
        this.passages = passages;
        this.sync = sync;
    }

    @GetMapping
    public EmbeddingProgressResponse progress() {
        return EmbeddingProgressResponse.from(passages.progress());
    }

    /** Bo het vector cu va lam lai o luong rieng. Trong luc cho, tim theo chu van dung duoc. */
    @PostMapping("/rebuild")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void rebuild() {
        passages.deleteVectors();
        sync.soon();
    }
}
