package dh13c4.minhduc.backend.tag;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TagService {

    private final TagRepository tags;

    public TagService(TagRepository tags) {
        this.tags = tags;
    }

    @Transactional(readOnly = true)
    public List<TagResponse> list() {
        return tags.findAll(Sort.by("name")).stream().map(TagResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public TagResponse get(Long id) {
        return TagResponse.from(find(id));
    }

    @Transactional
    public TagResponse create(TagRequest request) {
        String name = request.name().strip();
        if (tags.existsByName(name)) {
            throw nameTaken();
        }
        Tag tag = new Tag();
        tag.setName(name);
        tag.setColor(request.color());
        return TagResponse.from(tags.save(tag));
    }

    @Transactional
    public TagResponse update(Long id, TagRequest request) {
        Tag tag = find(id);
        String name = request.name().strip();
        if (tags.existsByNameAndIdNot(name, id)) {
            throw nameTaken();
        }
        tag.setName(name);
        tag.setColor(request.color());
        return TagResponse.from(tags.save(tag));
    }

    /** Xoa Tag: DB tu go cac lien ket trong task_tag (ON DELETE CASCADE). */
    @Transactional
    public void delete(Long id) {
        tags.delete(find(id));
    }

    private Tag find(Long id) {
        return tags.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Khong tim thay tag " + id));
    }

    private static ResponseStatusException nameTaken() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Ten tag da ton tai");
    }
}
