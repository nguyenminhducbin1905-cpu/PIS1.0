package dh13c4.minhduc.backend.event;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {

    List<CalendarEvent> findByTaskIdOrderByStartAtAscIdAsc(Long taskId);

    List<CalendarEvent> findByProjectIdOrderByStartAtAscIdAsc(Long projectId);

    List<CalendarEvent> findAllByOrderByStartAtAscIdAsc();

    /**
     * Su kien chong len khoang [rangeStart, rangeEnd) (endAt loai tru); su kien dai 0 phut tinh theo diem bat dau.
     * Cung dinh nghia voi EventTimes.overlaps, chi la loc so bo truoc khi trai ra tung ngay.
     */
    @Query("""
            select e from CalendarEvent e
            where e.startAt < :rangeEnd
              and (e.endAt > :rangeStart or (e.endAt = e.startAt and e.startAt >= :rangeStart))
            order by e.startAt, e.id
            """)
    List<CalendarEvent> findOverlapping(
            @Param("rangeStart") Instant rangeStart, @Param("rangeEnd") Instant rangeEnd);
}
