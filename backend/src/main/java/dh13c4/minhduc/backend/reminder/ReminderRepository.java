package dh13c4.minhduc.backend.reminder;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    /**
     * Id cac nhac theo trang thai da toi luc xet: lan thu tiep (nextAttemptAt) neu co, khong thi gio nhac; som nhat
     * truoc. Bo lap lich dung voi PENDING va gioi han so nhac moi vong.
     */
    @Query("select r.id from Reminder r where r.status = :status"
            + " and coalesce(r.nextAttemptAt, r.remindAt) <= :now"
            + " order by coalesce(r.nextAttemptAt, r.remindAt), r.id")
    List<Long> findDueIds(@Param("status") ReminderStatus status, @Param("now") Instant now, Pageable pageable);

    List<Reminder> findByTaskIdInOrderByRemindAtAscIdAsc(Collection<Long> taskIds);

    List<Reminder> findByEventIdOrderByRemindAtAscIdAsc(Long eventId);

    /** Nhac gio tuyet doi cua mot task theo trang thai (de doi gio khi doi han); khong gom nhac tu dong. */
    List<Reminder> findByTaskIdAndStatusAndMinutesBeforeDueIsNull(Long taskId, ReminderStatus status);

    /** Nhac tu dong truoc han cua mot task; toi da mot (chi muc duy nhat uq_reminder_before_due_task). */
    Optional<Reminder> findByTaskIdAndMinutesBeforeDueIsNotNull(Long taskId);

    /** Nhac con cho gui cua mot su kien (de doi gio khi doi gio su kien). */
    List<Reminder> findByEventIdAndStatus(Long eventId, ReminderStatus status);

    /** Nhac gui loi cho banner do, moi nhat truoc. */
    List<Reminder> findByStatusOrderByRemindAtDescIdDesc(ReminderStatus status);

    /** Nhac bo qua theo ly do, ket thuc sau moc cho truoc (banner vang 48 gio), moi nhat truoc. */
    List<Reminder> findByStatusAndSkipReasonAndFinishedAtAfterOrderByFinishedAtDescIdDesc(
            ReminderStatus status, SkipReason skipReason, Instant finishedAfter);
}
