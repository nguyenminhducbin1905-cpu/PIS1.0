package dh13c4.minhduc.backend.ai;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ClaudeRequestRepository extends JpaRepository<ClaudeRequest, Long> {

    List<ClaudeRequest> findTop20BySentAtIsNotNullOrderBySentAtDescIdDesc();

    long countBySentAtGreaterThanEqual(Instant from);

    void deleteByStatus(ClaudeStatus status);

    /** Mot cau lenh duy nhat, nen hai lan bam cung luc thi chi mot lan duoc 1; lan kia duoc 0. */
    @Modifying(clearAutomatically = true)
    @Query("""
            update ClaudeRequest r set r.status = ClaudeStatus.SENDING, r.context = :context, r.sentAt = :now
            where r.id = :id and r.status = ClaudeStatus.DRAFT
            """)
    int startSending(@Param("id") Long id, @Param("context") String context, @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("""
            update ClaudeRequest r
            set r.status = ClaudeStatus.FAILED, r.failure = ClaudeFailure.LOST, r.finishedAt = :now
            where r.status = ClaudeStatus.SENDING and r.sentAt < :sentBefore
            """)
    int closeLost(@Param("sentBefore") Instant sentBefore, @Param("now") Instant now);
}
