package dh13c4.minhduc.backend.event;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Quy doi thoi gian cua lich (SRS E2, E6), lop thuan: khong phu thuoc Spring hay DB. Day la NOI DUY NHAT doi
 * ngay gio dia phuong (theo mui gio tai khoan) sang moc tuyet doi luu trong DB va nguoc lai, va trai su kien ra
 * tung ngay. Test cua lop nay la hang rao duy nhat bao ve viec moc ca ngay dung nua dem theo mui gio tai khoan.
 *
 * <p>Quy uoc: ngay ket thuc trong API la BAO GOM; end_at trong DB la LOAI TRU (ca ngay: 00:00 ngay sau ngay cuoi).
 */
public final class EventTimes {

    /** Thoi gian theo gio dia phuong, dang API nhan va tra. Ca ngay thi startTime, endTime rong. */
    public record LocalSpan(
            boolean allDay, LocalDate startDate, LocalDate endDate, LocalTime startTime, LocalTime endTime) {
    }

    /** Moc tuyet doi luu trong DB; endAt loai tru. */
    public record Span(Instant startAt, Instant endAt) {
    }

    /** Mot su kien dua vao agenda. */
    public record Item(Long id, boolean allDay, Instant startAt, Instant endAt) {
    }

    /**
     * Mot su kien tren mot ngay. startTime rong neu bat dau tu ngay truoc (hoac ca ngay); endTime rong neu keo
     * sang ngay sau, ket thuc dung 00:00 ngay sau, hoac ca ngay.
     */
    public record DayItem(
            Long id,
            boolean allDay,
            LocalTime startTime,
            LocalTime endTime,
            boolean continuesFromPreviousDay,
            boolean continuesToNextDay) {
    }

    public record Day(LocalDate date, List<DayItem> items) {
    }

    /** Ca ngay truoc, roi muc keo dai tu hom truoc, roi theo gio bat dau. */
    private static final Comparator<DayItem> DAY_ORDER = Comparator
            .comparing((DayItem item) -> !item.allDay())
            .thenComparing(item -> !item.continuesFromPreviousDay())
            .thenComparing(DayItem::startTime, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(DayItem::id);

    private EventTimes() {
    }

    /**
     * Gio dia phuong sang moc tuyet doi. Sai thi nem IllegalArgumentException (service doi thanh 400): thieu ngay,
     * ngay ket thuc truoc ngay bat dau, ca ngay ma co gio, co gio ma thieu gio, gio ket thuc truoc gio bat dau.
     */
    public static Span toSpan(LocalSpan local, ZoneId zone) {
        if (local.startDate() == null || local.endDate() == null) {
            throw invalid("Can ngay bat dau va ngay ket thuc");
        }
        if (local.endDate().isBefore(local.startDate())) {
            throw invalid("Ngay ket thuc phai tu ngay bat dau tro di");
        }
        if (local.allDay()) {
            if (local.startTime() != null || local.endTime() != null) {
                throw invalid("Su kien ca ngay khong co gio");
            }
            return new Span(startOfDay(local.startDate(), zone), startOfDay(local.endDate().plusDays(1), zone));
        }
        if (local.startTime() == null || local.endTime() == null) {
            throw invalid("Su kien co gio can gio bat dau va gio ket thuc");
        }
        Instant startAt = toInstant(local.startDate(), local.startTime(), zone);
        Instant endAt = toInstant(local.endDate(), local.endTime(), zone);
        if (endAt.isBefore(startAt)) {
            throw invalid("Gio ket thuc phai tu gio bat dau tro di");
        }
        return new Span(startAt, endAt);
    }

    /** Moc tuyet doi sang gio dia phuong; nguoc chieu cua {@link #toSpan}. */
    public static LocalSpan toLocal(Span span, boolean allDay, ZoneId zone) {
        ZonedDateTime start = span.startAt().atZone(zone);
        ZonedDateTime end = span.endAt().atZone(zone);
        if (allDay) {
            return new LocalSpan(true, start.toLocalDate(), end.toLocalDate().minusDays(1), null, null);
        }
        return new LocalSpan(false, start.toLocalDate(), end.toLocalDate(), start.toLocalTime(), end.toLocalTime());
    }

    /**
     * Mot ngay gio dia phuong sang moc tuyet doi (gio bat dau, ket thuc cua su kien; gio nhac viec, SRS R12). Gio roi
     * vao khoang nhay gio mua he (Viet Nam khong co) thi theo quy tac cua ZonedDateTime.of.
     */
    public static Instant toInstant(LocalDate date, LocalTime time, ZoneId zone) {
        return ZonedDateTime.of(date, time, zone).toInstant();
    }

    /** Moc tuyet doi sang ngay gio dia phuong; nguoc chieu cua {@link #toInstant}. */
    public static LocalDateTime toLocalDateTime(Instant instant, ZoneId zone) {
        return LocalDateTime.ofInstant(instant, zone);
    }

    /** 00:00 cua mot ngay theo mui gio tai khoan, la moc tuyet doi. */
    public static Instant startOfDay(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }

    /**
     * Trai su kien ra tung ngay tu {@code from} den {@code to} (ca hai bao gom). Su kien hien o ngay D neu
     * [startAt, endAt) chong len [00:00 D, 00:00 D+1) theo mui gio tai khoan; dai 0 phut hien o ngay bat dau.
     */
    public static List<Day> agenda(Collection<Item> items, LocalDate from, LocalDate to, ZoneId zone) {
        List<Day> days = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            Instant dayStart = startOfDay(date, zone);
            Instant dayEnd = startOfDay(date.plusDays(1), zone);
            List<DayItem> dayItems = new ArrayList<>();
            for (Item item : items) {
                if (overlaps(item, dayStart, dayEnd)) {
                    dayItems.add(toDayItem(item, dayStart, dayEnd, zone));
                }
            }
            dayItems.sort(DAY_ORDER);
            days.add(new Day(date, List.copyOf(dayItems)));
        }
        return days;
    }

    static boolean overlaps(Item item, Instant dayStart, Instant dayEnd) {
        if (item.startAt().equals(item.endAt())) {
            return !item.startAt().isBefore(dayStart) && item.startAt().isBefore(dayEnd);
        }
        return item.startAt().isBefore(dayEnd) && item.endAt().isAfter(dayStart);
    }

    private static DayItem toDayItem(Item item, Instant dayStart, Instant dayEnd, ZoneId zone) {
        boolean fromPreviousDay = item.startAt().isBefore(dayStart);
        boolean toNextDay = item.endAt().isAfter(dayEnd);
        LocalTime startTime = item.allDay() || fromPreviousDay ? null : item.startAt().atZone(zone).toLocalTime();
        LocalTime endTime = item.allDay() || toNextDay || item.endAt().equals(dayEnd)
                ? null
                : item.endAt().atZone(zone).toLocalTime();
        return new DayItem(item.id(), item.allDay(), startTime, endTime, fromPreviousDay, toNextDay);
    }

    private static IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(message);
    }
}
