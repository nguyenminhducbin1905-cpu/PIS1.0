package dh13c4.minhduc.backend.suggestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dh13c4.minhduc.backend.event.CalendarEvent;
import dh13c4.minhduc.backend.event.CalendarEventRepository;
import dh13c4.minhduc.backend.project.Project;
import dh13c4.minhduc.backend.project.ProjectRepository;
import dh13c4.minhduc.backend.support.TaskTestData;
import dh13c4.minhduc.backend.task.Priority;
import dh13c4.minhduc.backend.task.Task;
import dh13c4.minhduc.backend.task.TaskRepository;
import dh13c4.minhduc.backend.task.TaskRescheduleHistory;
import dh13c4.minhduc.backend.task.TaskRescheduleHistoryRepository;
import dh13c4.minhduc.backend.task.TaskStatus;
import dh13c4.minhduc.backend.today.TaskSnapshotReader;
import dh13c4.minhduc.backend.user.OwnerAccount;
import dh13c4.minhduc.backend.work.WorkStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quet mot luot moi sang (SRS P3 den P6, P12) qua DB that pis_test, trong transaction cua test (tu rollback). Moi ca
 * bat dau voi danh sach viec va lich trong, vi luat xet moi viec co trong DB. Tung luat kiem ky o SuggestionRulesTest;
 * o day kiem phan doc du lieu, ghi de xuat va nho tu hom truoc.
 */
@SpringBootTest
@Transactional
class SuggestionScanTest {

    /** Thu Tu 14/07/2032. */
    private static final LocalDate DAY = LocalDate.of(2032, 7, 14);

    @Autowired
    private SuggestionScan scan;

    @Autowired
    private SuggestionRepository suggestions;

    @Autowired
    private TaskRepository tasks;

    @Autowired
    private TaskSnapshotReader snapshots;

    @Autowired
    private TaskRescheduleHistoryRepository reschedules;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private CalendarEventRepository events;

    @Autowired
    private OwnerAccount owner;

    @BeforeEach
    void startEmpty() {
        events.deleteAllInBatch();
        tasks.deleteAllInBatch();
    }

    @Test
    void eachRuleReadsItsDataAndTheRowKeepsWhatWasShown() {
        long first = event("Họp nhóm", at(DAY.plusDays(1), "15:00"), at(DAY.plusDays(1), "16:30"), false);
        long second = event("Gặp cô", at(DAY.plusDays(1), "16:00"), at(DAY.plusDays(1), "17:00"), false);
        for (int i = 0; i < 7; i++) {
            task("Việc " + i, null, at(DAY.plusDays(2), "23:59"));
        }
        long postponed = task("Viết CV", null, at(DAY.plusDays(3), "23:59"));
        postpone(postponed, 3);

        scan.scan(at(DAY, "07:00"));

        assertThat(today(DAY))
                .extracting(Suggestion::getKind, Suggestion::getMessage, Suggestion::getTaskId,
                        Suggestion::getEventId, Suggestion::getOtherEventId)
                .containsExactly(
                        tuple(SuggestionKind.CLASH,
                                "Thứ Năm 15/07: Họp nhóm (15:00–16:30) trùng giờ với Gặp cô (16:00–17:00).",
                                null, first, second),
                        tuple(SuggestionKind.BUSY_DAY, "Thứ Sáu 16/07 có 7 việc cùng đến hạn.", null, null, null),
                        tuple(SuggestionKind.POSTPONED, "Viết CV đã dời 3 lần, hạn hiện tại là 17/07.",
                                postponed, null, null));
        assertThat(today(DAY)).allSatisfy(row -> {
            assertThat(row.getMode()).isEqualTo(SuggestionMode.SILENT);
            assertThat(row.getAnswer()).isNull();
            assertThat(row.getAnsweredAt()).isNull();
        });
    }

    /** T4: nam subtask lay han cua task cha thi ra mot de xuat cho task cha; subtask co han rieng thi ra rieng. */
    @Test
    void subtasksInheritingADueDateGiveOneSuggestionForTheParent() {
        long parent = task("Ôn TOEIC", null, at(DAY.minusDays(5), "23:59"));
        for (int i = 1; i <= 5; i++) {
            task("Buổi " + i, parent, null);
        }
        long own = task("Thi thử", parent, at(DAY.minusDays(3), "23:59"));

        scan.scan(at(DAY, "07:00"));

        assertThat(today(DAY)).extracting(Suggestion::getTaskId, Suggestion::getMessage).containsExactly(
                tuple(parent, "Ôn TOEIC quá hạn 5 ngày, hạn là 09/07."),
                tuple(own, "Thi thử (thuộc \"Ôn TOEIC\") quá hạn 3 ngày, hạn là 11/07."));
    }

    /** Viec duoc xet theo T3, mot lan doi theo S5, su kien ca ngay khong tinh la trung gio (P4). */
    @Test
    void closedWorkSmallEditsAndAllDayEventsAreIgnored() {
        Task done = TaskTestData.task(null, null, TaskStatus.DONE, 100);
        done.setDueAt(at(DAY.minusDays(9), "23:59"));
        tasks.saveAndFlush(done);
        Project archived = new Project();
        archived.setName("zz-test-project");
        archived.setStatus(WorkStatus.ARCHIVED);
        Task inClosedProject = TaskTestData.task(projects.saveAndFlush(archived).getId(), null, TaskStatus.TODO, 0);
        inClosedProject.setDueAt(at(DAY.minusDays(9), "23:59"));
        tasks.saveAndFlush(inClosedProject);
        long edited = task("Chỉ sửa giờ", null, at(DAY.plusDays(3), "17:00"));
        for (int i = 0; i < 3; i++) {
            reschedule(edited, at(DAY.plusDays(3), "2" + i + ":00"), at(DAY.plusDays(3), "17:00"));
        }
        event("Nghỉ lễ", at(DAY.plusDays(1), "00:00"), at(DAY.plusDays(2), "00:00"), true);
        event("Họp nhóm", at(DAY.plusDays(1), "15:00"), at(DAY.plusDays(1), "16:00"), false);

        scan.scan(at(DAY, "07:00"));

        assertThat(today(DAY)).isEmpty();
    }

    /** Lich xet tu bay gio den het ngay today + 7 (P4). */
    @Test
    void clashesAreLookedForFromNowToTheEndOfTheSeventhDay() {
        clash(DAY, "05:00", "06:30");
        clash(DAY.plusDays(7), "23:00", "23:59");
        clash(DAY.plusDays(8), "00:00", "01:00");

        scan.scan(at(DAY, "07:00"));

        assertThat(today(DAY)).extracting(Suggestion::getMessage).singleElement().asString()
                .startsWith("Thứ Tư 21/07: ");
    }

    @Test
    void theChoiceIsMadeOncePerDay() {
        long first = task("Viết CV", null, at(DAY.minusDays(5), "23:59"));
        scan.scan(at(DAY, "07:00"));
        task("Mới thêm", null, at(DAY.minusDays(5), "23:59"));

        scan.scan(at(DAY, "07:15"));

        assertThat(today(DAY)).extracting(Suggestion::getTaskId).containsExactly(first);
    }

    @Test
    void anIgnoredSuggestionComesBackAfterThreeDaysAndAnAnsweredOneAfterSeven() {
        long ignored = task("Không bấm", null, at(DAY.minusDays(9), "23:59"));
        long answered = task("Đã bấm", null, at(DAY.minusDays(8), "23:59"));
        scan.scan(at(DAY, "07:00"));
        assertThat(today(DAY)).extracting(Suggestion::getTaskId).containsExactly(ignored, answered);
        Suggestion pressed = today(DAY).getLast();
        pressed.setAnswer(SuggestionAnswer.USEFUL);
        pressed.setAnsweredAt(at(DAY, "08:00"));
        suggestions.saveAndFlush(pressed);

        for (int day = 1; day <= 7; day++) {
            scan.scan(at(DAY.plusDays(day), "07:00"));
        }

        assertThat(List.of(1, 2, 3, 4, 5, 6, 7)).filteredOn(day -> suggestedOn(DAY.plusDays(day), ignored))
                .containsExactly(3, 6);
        assertThat(List.of(1, 2, 3, 4, 5, 6, 7)).filteredOn(day -> suggestedOn(DAY.plusDays(day), answered))
                .containsExactly(7);
    }

    @Test
    void aNewDueDateIsANewSituation() {
        long id = task("Viết CV", null, at(DAY.minusDays(9), "23:59"));
        scan.scan(at(DAY, "07:00"));
        Task moved = tasks.findById(id).orElseThrow();
        moved.setDueAt(at(DAY.minusDays(4), "23:59"));
        tasks.saveAndFlush(moved);

        scan.scan(at(DAY.plusDays(1), "07:00"));

        assertThat(today(DAY.plusDays(1))).extracting(Suggestion::getMessage)
                .containsExactly("Viết CV quá hạn 5 ngày, hạn là 10/07.");
    }

    @Test
    void whenTurnedOffNothingIsWritten() {
        task("Viết CV", null, at(DAY.minusDays(5), "23:59"));
        SuggestionSettings off = new SuggestionSettings("off", Set.of(SuggestionKind.OVERDUE), 7, 3, 3);

        new SuggestionScan(off, suggestions, snapshots, reschedules, events, owner).scan(at(DAY, "07:00"));

        assertThat(today(DAY)).isEmpty();
    }

    // ---- Ham phu ----

    private Instant at(LocalDate day, String time) {
        return day.atTime(LocalTime.parse(time)).atZone(owner.zone()).toInstant();
    }

    private List<Suggestion> today(LocalDate day) {
        return suggestions.findBySuggestedOnOrderById(day);
    }

    private boolean suggestedOn(LocalDate day, long taskId) {
        return today(day).stream().anyMatch(row -> row.getTaskId() == taskId);
    }

    private long task(String title, Long parentTaskId, Instant dueAt) {
        Task task = TaskTestData.task(null, parentTaskId, TaskStatus.TODO, 0);
        task.setTitle(title);
        task.setPriority(Priority.MEDIUM);
        task.setDueAt(dueAt);
        return tasks.saveAndFlush(task).getId();
    }

    /** Doi han cua mot viec tung ngay mot, tung nay lan. */
    private void postpone(long taskId, int times) {
        for (int i = 0; i < times; i++) {
            reschedule(taskId, at(DAY.plusDays(i), "23:59"), at(DAY.plusDays(i + 1), "23:59"));
        }
    }

    private void reschedule(long taskId, Instant oldDueAt, Instant newDueAt) {
        TaskRescheduleHistory row = new TaskRescheduleHistory();
        row.setTaskId(taskId);
        row.setOldDueAt(oldDueAt);
        row.setNewDueAt(newDueAt);
        reschedules.saveAndFlush(row);
    }

    private void clash(LocalDate day, String start, String end) {
        event("Một", at(day, start), at(day, end), false);
        event("Hai", at(day, start), at(day, end), false);
    }

    private long event(String title, Instant startAt, Instant endAt, boolean allDay) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle(title);
        event.setStartAt(startAt);
        event.setEndAt(endAt);
        event.setAllDay(allDay);
        return events.saveAndFlush(event).getId();
    }
}
