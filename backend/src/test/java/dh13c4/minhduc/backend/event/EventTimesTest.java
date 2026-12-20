package dh13c4.minhduc.backend.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.event.EventTimes.Day;
import dh13c4.minhduc.backend.event.EventTimes.DayItem;
import dh13c4.minhduc.backend.event.EventTimes.Item;
import dh13c4.minhduc.backend.event.EventTimes.LocalSpan;
import dh13c4.minhduc.backend.event.EventTimes.Span;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Bo test bien mui gio cho lich (SRS E2, E6), thuan, voi mui gio co dinh UTC+7. Day la hang rao duy nhat bao ve viec
 * moc ca ngay dung nua dem theo mui gio tai khoan va viec gom dung ngay (DB khong kiem duoc).
 */
class EventTimesTest {

    /** UTC+7, khong co gio mua he. */
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final LocalDate D19 = LocalDate.of(2031, 3, 19);
    private static final LocalDate D20 = LocalDate.of(2031, 3, 20);
    private static final LocalDate D21 = LocalDate.of(2031, 3, 21);
    private static final LocalDate D22 = LocalDate.of(2031, 3, 22);
    private static final LocalDate D23 = LocalDate.of(2031, 3, 23);

    private static LocalSpan timed(LocalDate startDate, String startTime, LocalDate endDate, String endTime) {
        return new LocalSpan(false, startDate, endDate, LocalTime.parse(startTime), LocalTime.parse(endTime));
    }

    private static LocalSpan allDay(LocalDate startDate, LocalDate endDate) {
        return new LocalSpan(true, startDate, endDate, null, null);
    }

    private static Item item(long id, LocalSpan local) {
        Span span = EventTimes.toSpan(local, ZONE);
        return new Item(id, local.allDay(), span.startAt(), span.endAt());
    }

    private static List<DayItem> itemsOn(List<Day> days, LocalDate date) {
        return days.stream().filter(day -> day.date().equals(date)).findFirst().orElseThrow().items();
    }

    // ---- Quy doi gio dia phuong sang moc tuyet doi ----

    @Test
    void aSingleLocalTimeConvertsBothWays() {
        // 06:30 ngay 20 o Viet Nam la 23:30 ngay 19 theo UTC (gio nhac viec dung ham nay, SRS R12).
        Instant instant = EventTimes.toInstant(D20, LocalTime.of(6, 30), ZONE);

        assertThat(instant).isEqualTo(Instant.parse("2031-03-19T23:30:00Z"));
        assertThat(EventTimes.toLocalDateTime(instant, ZONE)).isEqualTo(D20.atTime(6, 30));
    }

    @Test
    void anEventAtHalfPastMidnightIsStoredOnThePreviousUtcDay() {
        Span span = EventTimes.toSpan(timed(D20, "00:30", D20, "01:30"), ZONE);

        assertThat(span.startAt()).isEqualTo(Instant.parse("2031-03-19T17:30:00Z"));
        assertThat(span.endAt()).isEqualTo(Instant.parse("2031-03-19T18:30:00Z"));
    }

    @Test
    void anAllDayEventIsAnchoredOnLocalMidnightsWithAnExclusiveEnd() {
        // 20 den 22 (bao gom): 00:00 ngay 20 den 00:00 ngay 23, theo gio Viet Nam (khong phai 00:00 UTC).
        Span span = EventTimes.toSpan(allDay(D20, D22), ZONE);

        assertThat(span.startAt()).isEqualTo(Instant.parse("2031-03-19T17:00:00Z"));
        assertThat(span.endAt()).isEqualTo(Instant.parse("2031-03-22T17:00:00Z"));
    }

    @Test
    void aSingleDayAllDayEventLastsExactlyOneDay() {
        Span span = EventTimes.toSpan(allDay(D20, D20), ZONE);

        assertThat(span.startAt()).isEqualTo(Instant.parse("2031-03-19T17:00:00Z"));
        assertThat(Duration.between(span.startAt(), span.endAt())).isEqualTo(Duration.ofDays(1));
    }

    static Stream<LocalSpan> roundTripCases() {
        return Stream.of(
                timed(D20, "00:30", D20, "01:30"),
                timed(D20, "23:30", D21, "01:00"),
                timed(D20, "22:00", D21, "00:00"),
                timed(D20, "10:00", D20, "10:00"),
                allDay(D20, D20),
                allDay(D20, D22));
    }

    /** Bat loi lech mot ngay giua quy uoc "bao gom trong API" va "loai tru trong DB". */
    @ParameterizedTest
    @MethodSource("roundTripCases")
    void savingThenReadingBackGivesExactlyTheSameLocalValues(LocalSpan sent) {
        LocalSpan readBack = EventTimes.toLocal(EventTimes.toSpan(sent, ZONE), sent.allDay(), ZONE);

        assertThat(readBack).isEqualTo(sent);
    }

    @Test
    void invalidTimesAreRejected() {
        // Ngay ket thuc truoc ngay bat dau.
        assertThatThrownBy(() -> EventTimes.toSpan(allDay(D21, D20), ZONE))
                .isInstanceOf(IllegalArgumentException.class);
        // Ca ngay ma co gio.
        assertThatThrownBy(() -> EventTimes.toSpan(new LocalSpan(true, D20, D20, LocalTime.of(9, 0), null), ZONE))
                .isInstanceOf(IllegalArgumentException.class);
        // Co gio ma thieu gio ket thuc.
        assertThatThrownBy(() -> EventTimes.toSpan(new LocalSpan(false, D20, D20, LocalTime.of(9, 0), null), ZONE))
                .isInstanceOf(IllegalArgumentException.class);
        // Gio ket thuc truoc gio bat dau.
        assertThatThrownBy(() -> EventTimes.toSpan(timed(D20, "10:00", D20, "09:00"), ZONE))
                .isInstanceOf(IllegalArgumentException.class);
        // Thieu ngay.
        assertThatThrownBy(() -> EventTimes.toSpan(new LocalSpan(true, null, D20, null, null), ZONE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---- Gom theo ngay (agenda) ----

    @Test
    void anEventJustAfterLocalMidnightAppearsOnlyOnItsLocalDay() {
        // Trong DB la 17:30 ngay 19 UTC; gom theo UTC se sai sang ngay 19.
        List<Day> days = EventTimes.agenda(List.of(item(1, timed(D20, "00:30", D20, "01:30"))), D19, D21, ZONE);

        assertThat(itemsOn(days, D19)).isEmpty();
        assertThat(itemsOn(days, D21)).isEmpty();
        List<DayItem> onD20 = itemsOn(days, D20);
        assertThat(onD20).hasSize(1);
        assertThat(onD20.get(0).startTime()).isEqualTo(LocalTime.of(0, 30));
        assertThat(onD20.get(0).endTime()).isEqualTo(LocalTime.of(1, 30));
        assertThat(onD20.get(0).continuesFromPreviousDay()).isFalse();
        assertThat(onD20.get(0).continuesToNextDay()).isFalse();
    }

    @Test
    void anOvernightEventAppearsOnBothDays() {
        List<Day> days = EventTimes.agenda(List.of(item(1, timed(D20, "23:30", D21, "01:00"))), D19, D22, ZONE);

        assertThat(itemsOn(days, D19)).isEmpty();
        assertThat(itemsOn(days, D22)).isEmpty();

        DayItem first = itemsOn(days, D20).get(0);
        assertThat(first.startTime()).isEqualTo(LocalTime.of(23, 30));
        assertThat(first.endTime()).isNull();
        assertThat(first.continuesToNextDay()).isTrue();

        DayItem second = itemsOn(days, D21).get(0);
        assertThat(second.startTime()).isNull();
        assertThat(second.endTime()).isEqualTo(LocalTime.of(1, 0));
        assertThat(second.continuesFromPreviousDay()).isTrue();
        assertThat(second.continuesToNextDay()).isFalse();
    }

    @Test
    void aThreeDayAllDayEventAppearsOnEachDayAndNowhereElse() {
        List<Day> days = EventTimes.agenda(List.of(item(1, allDay(D20, D22))), D19, D23, ZONE);

        assertThat(itemsOn(days, D19)).isEmpty();
        assertThat(itemsOn(days, D23)).isEmpty();
        for (LocalDate date : List.of(D20, D21, D22)) {
            List<DayItem> items = itemsOn(days, date);
            assertThat(items).hasSize(1);
            assertThat(items.get(0).allDay()).isTrue();
            assertThat(items.get(0).startTime()).isNull();
            assertThat(items.get(0).endTime()).isNull();
        }
        assertThat(itemsOn(days, D20).get(0).continuesFromPreviousDay()).isFalse();
        assertThat(itemsOn(days, D21).get(0).continuesFromPreviousDay()).isTrue();
        assertThat(itemsOn(days, D21).get(0).continuesToNextDay()).isTrue();
        assertThat(itemsOn(days, D22).get(0).continuesToNextDay()).isFalse();
    }

    @Test
    void aSingleDayAllDayEventAppearsOnlyOnThatDay() {
        List<Day> days = EventTimes.agenda(List.of(item(1, allDay(D20, D20))), D19, D21, ZONE);

        assertThat(itemsOn(days, D19)).isEmpty();
        assertThat(itemsOn(days, D20)).hasSize(1);
        assertThat(itemsOn(days, D21)).isEmpty();
    }

    @Test
    void anEventEndingExactlyAtMidnightDoesNotSpillIntoTheNextDay() {
        List<Day> days = EventTimes.agenda(List.of(item(1, timed(D20, "22:00", D21, "00:00"))), D20, D21, ZONE);

        DayItem onD20 = itemsOn(days, D20).get(0);
        assertThat(onD20.endTime()).isNull();
        assertThat(onD20.continuesToNextDay()).isFalse();
        assertThat(itemsOn(days, D21)).isEmpty();
    }

    @Test
    void aZeroLengthEventAppearsOnItsStartDay() {
        List<Day> days = EventTimes.agenda(List.of(item(1, timed(D20, "10:00", D20, "10:00"))), D19, D21, ZONE);

        assertThat(itemsOn(days, D19)).isEmpty();
        assertThat(itemsOn(days, D20)).hasSize(1);
        assertThat(itemsOn(days, D21)).isEmpty();
    }

    @Test
    void anEventStartingBeforeTheRangeIsIncluded() {
        List<Day> days = EventTimes.agenda(List.of(item(1, allDay(D19, D21))), D20, D20, ZONE);

        assertThat(days).hasSize(1);
        assertThat(itemsOn(days, D20)).hasSize(1);
        assertThat(itemsOn(days, D20).get(0).continuesFromPreviousDay()).isTrue();
    }

    @Test
    void itemsAreOrderedAllDayThenContinuingThenByStartTime() {
        List<Item> items = List.of(
                item(1, timed(D21, "09:00", D21, "10:00")),
                item(2, timed(D21, "07:00", D21, "08:00")),
                item(3, timed(D20, "23:30", D21, "01:00")),
                item(4, allDay(D21, D21)));

        List<Day> days = EventTimes.agenda(items, D21, D21, ZONE);

        assertThat(itemsOn(days, D21)).extracting(DayItem::id).containsExactly(4L, 3L, 2L, 1L);
    }

    @Test
    void everyDayOfTheRangeIsPresentEvenWhenEmpty() {
        List<Day> days = EventTimes.agenda(List.of(), D19, D23, ZONE);

        assertThat(days).extracting(Day::date).containsExactly(D19, D20, D21, D22, D23);
        assertThat(days).allSatisfy(day -> assertThat(day.items()).isEmpty());
    }
}
