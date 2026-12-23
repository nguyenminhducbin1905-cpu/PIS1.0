package dh13c4.minhduc.backend.reminder;

import dh13c4.minhduc.backend.work.ConflictCode;
import dh13c4.minhduc.backend.work.WorkTransitionException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Luat gui nhac viec (SRS R12), lop thuan: khong phu thuoc Spring hay DB. Day la NOI DUY NHAT quyet dinh khi nao
 * gui, bo qua hay cho; trang thai sau moi lan thu; Gui lai; cach doi gio nhac khi doi han task hay doi gio su kien; va
 * gio cua nhac tu dong truoc han.
 * Moi trang thai tra ve phai thoa cac CHECK cua V6: finishedAt rong khi va chi khi PENDING; skipReason co khi va chi
 * khi SKIPPED; attempts khong am.
 */
public final class ReminderRules {

    /** Chu "tre X" trong tin chi ghi khi tre tu moc nay tro len; duoi moc la do tre binh thuong cua chu ky quet. */
    public static final Duration LATE_NOTE_THRESHOLD = Duration.ofMinutes(5);

    /** Khoang cho truoc lan thu lai thu 1, 2, 3 (tinh tu lan thu truoc); lan cuoi khoang 15 phut sau lan dau. */
    static final List<Duration> RETRY_DELAYS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(4), Duration.ofMinutes(10));

    /** Tong so lan thu toi da cho loi tam thoi va loi bat ngo (lan dau cong so lan thu lai). */
    public static final int MAX_ATTEMPTS = RETRY_DELAYS.size() + 1;

    /** Nhac tu dong cua task: truoc han bay nhieu phut. */
    public static final int AUTO_MINUTES_BEFORE_DUE = 60;

    /** Nam truong trang thai gui do luat quan ly. */
    public record State(
            ReminderStatus status, int attempts, Instant nextAttemptAt, Instant finishedAt, SkipReason skipReason) {

        /** Nhac moi tao: chua thu lan nao. */
        public static State pending() {
            return new State(ReminderStatus.PENDING, 0, null, null, null);
        }
    }

    /** Viec bo lap lich phai lam voi mot nhac PENDING o mot thoi diem. */
    public enum Decision {
        /** Chua toi gio (hoac chua toi lan thu tiep). */
        WAIT,
        SEND,
        /** Qua cua so gui bu: bo qua, hien banner vang. */
        SKIP_LATE,
        /** Dich da dong: bo qua, khong hien banner. */
        SKIP_TARGET_CLOSED
    }

    /** Ket qua mot lan goi kenh gui (hoac loi trong ma khi xu ly nhac do). */
    public enum AttemptResult {
        DELIVERED,
        /** Kenh tu choi vinh vien (Telegram 400, 401, 403): thu lai cung khong khoi. */
        PERMANENT_ERROR,
        /** Loi mang, het thoi gian cho, 5xx, 429. */
        TRANSIENT_ERROR,
        /** Loi bat ngo trong ma khi xu ly nhac: tinh nhu mot lan thu that bai, de khong nam PENDING mai. */
        INTERNAL_ERROR
    }

    private ReminderRules() {
    }

    // ---- Gui, bo qua, cho ----

    /**
     * Quyet dinh cho mot nhac PENDING. Moc de xet la nextAttemptAt neu co (lan thu lai, Gui lai), khong thi remindAt.
     * Dich da dong thi bo qua TARGET_CLOSED ke ca khi da tre (nguoi dung chu dong dong viec, khong phai loi). Tre
     * khong qua cua so (bao gom dung bang) thi gui bu; qua thi bo qua LATE.
     *
     * @param targetClosed task DONE hoac CANCELLED, hoac Project, Goal chua no khong con ACTIVE; su kien luon false
     */
    public static Decision decide(State state, Instant remindAt, boolean targetClosed, Instant now, Duration catchUpWindow) {
        requirePending(state);
        Instant dueAt = state.nextAttemptAt() != null ? state.nextAttemptAt() : remindAt;
        if (now.isBefore(dueAt)) {
            return Decision.WAIT;
        }
        if (targetClosed) {
            return Decision.SKIP_TARGET_CLOSED;
        }
        if (Duration.between(dueAt, now).compareTo(catchUpWindow) > 0) {
            return Decision.SKIP_LATE;
        }
        return Decision.SEND;
    }

    /**
     * Do tre de ghi "tre X" trong tin: LUON tinh tu remindAt (gio nhac goc), ke ca khi gui lai, de tin cua mot nhac
     * da lo ca ngay ghi dung "tre 1 ngay". Rong khi tre duoi {@link #LATE_NOTE_THRESHOLD}.
     */
    public static Optional<Duration> lateNote(Instant remindAt, Instant sentAt) {
        Duration late = Duration.between(remindAt, sentAt);
        return late.compareTo(LATE_NOTE_THRESHOLD) >= 0 ? Optional.of(late) : Optional.empty();
    }

    /** Bo qua mot nhac PENDING voi ly do cho truoc. */
    public static State skip(State state, SkipReason reason, Instant now) {
        requirePending(state);
        return new State(ReminderStatus.SKIPPED, state.attempts(), null, now, reason);
    }

    /**
     * Trang thai sau mot lan thu. Gui duoc thi SENT. Loi co dinh thi FAILED ngay. Loi tam thoi va loi bat ngo thi
     * thu lai sau 1, 4, 10 phut (voi 429 cho it nhat retryAfter); het luot thi FAILED.
     *
     * @param retryAfter thoi gian kenh yeu cau cho (Telegram 429), hoac null
     */
    public static State afterAttempt(State state, AttemptResult result, Duration retryAfter, Instant now) {
        requirePending(state);
        int attempts = state.attempts() + 1;
        return switch (result) {
            case DELIVERED -> new State(ReminderStatus.SENT, attempts, null, now, null);
            case PERMANENT_ERROR -> new State(ReminderStatus.FAILED, attempts, null, now, null);
            case TRANSIENT_ERROR, INTERNAL_ERROR -> {
                if (attempts >= MAX_ATTEMPTS) {
                    yield new State(ReminderStatus.FAILED, attempts, null, now, null);
                }
                Duration delay = RETRY_DELAYS.get(attempts - 1);
                if (retryAfter != null && retryAfter.compareTo(delay) > 0) {
                    delay = retryAfter;
                }
                yield new State(ReminderStatus.PENDING, attempts, now.plus(delay), null, null);
            }
        };
    }

    // ---- Gui lai ----

    /** Gui lai: chi nhac FAILED; ve PENDING, dem lai tu 0, thu ngay luc bam. remindAt giu nguyen (do tre tinh tu do). */
    public static State resend(State state, Instant now) {
        if (state.status() != ReminderStatus.FAILED) {
            throw new WorkTransitionException(ConflictCode.REMINDER_NOT_FAILED, "Chi gui lai duoc nhac dang FAILED");
        }
        return new State(ReminderStatus.PENDING, 0, now, null, null);
    }

    /**
     * Nhac FAILED co duoc gui lai HANG LOAT khong: chi khi gio nhac goc con trong cua so gui bu (cung luat voi gui bu
     * tu dong), de mot lan bam khong do ra hang loat tin tre nhieu ngay. Nhac cu hon gui lai tung cai.
     */
    public static boolean inBulkResendWindow(Instant remindAt, Instant now, Duration catchUpWindow) {
        return Duration.between(remindAt, now).compareTo(catchUpWindow) <= 0;
    }

    // ---- Nhac tu dong truoc han ----

    /** Gio cua nhac tu dong; rong khi task khong co han, hoac gio do da qua (con khong qua 60 phut toi han). */
    public static Optional<Instant> autoRemindAt(Instant dueAt, Instant now) {
        return Optional.ofNullable(dueAt)
                .map(due -> due.minus(Duration.ofMinutes(AUTO_MINUTES_BEFORE_DUE)))
                .filter(remindAt -> remindAt.isAfter(now));
    }

    // ---- Doi gio nhac theo dich (chi ap cho nhac PENDING; noi goi loc trang thai) ----

    /**
     * Doi han task: doi theo SO NGAY chenh lech giua ngay cua han cu va ngay cua han moi (theo mui gio tai khoan), giu
     * nguyen gio trong ngay cua nhac. Dat han lan dau hoac bo han (mot trong hai rong): khong doi.
     */
    public static Instant shiftForTaskDue(Instant remindAt, Instant oldDueAt, Instant newDueAt, ZoneId zone) {
        if (oldDueAt == null || newDueAt == null) {
            return remindAt;
        }
        return shiftByDays(remindAt, oldDueAt, newDueAt, zone);
    }

    /**
     * Doi gio hoac kieu su kien: co gio CA truoc va sau khi sua thi doi dung do lech gio bat dau (nhac "truoc 15 phut"
     * di theo gio bat dau). Con lai (ca ngay, doi giua ca ngay va co gio) doi theo so ngay cua ngay bat dau, giu gio
     * trong ngay (nhac "07:00 ngay dien ra" gan voi ngay, khong gan voi gio bat dau).
     */
    public static Instant shiftForEvent(
            Instant remindAt, Instant oldStartAt, boolean oldAllDay, Instant newStartAt, boolean newAllDay, ZoneId zone) {
        if (!oldAllDay && !newAllDay) {
            return remindAt.plus(Duration.between(oldStartAt, newStartAt));
        }
        return shiftByDays(remindAt, oldStartAt, newStartAt, zone);
    }

    private static Instant shiftByDays(Instant remindAt, Instant from, Instant to, ZoneId zone) {
        long days = ChronoUnit.DAYS.between(from.atZone(zone).toLocalDate(), to.atZone(zone).toLocalDate());
        return remindAt.atZone(zone).plusDays(days).toInstant();
    }

    private static void requirePending(State state) {
        if (state.status() != ReminderStatus.PENDING) {
            throw new IllegalStateException("Chi xu ly nhac PENDING, nhan " + state.status());
        }
    }
}
