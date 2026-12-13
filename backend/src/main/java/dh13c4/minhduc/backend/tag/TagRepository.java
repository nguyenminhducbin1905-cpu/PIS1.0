package dh13c4.minhduc.backend.tag;

import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    /** Dem so id ton tai trong tap cho truoc (kiem tra danh sach tag gui len cua Task). */
    long countByIdIn(Collection<Long> ids);
}
