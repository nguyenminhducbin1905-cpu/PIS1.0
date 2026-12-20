package dh13c4.minhduc.backend.dashboard;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Trang Thong ke (SRS S1 den S10). today, now theo mui gio tai khoan (now tinh den phut) de giao dien khong dung dong ho
 * trinh duyet. from, to la khoang da ap dung (bao gom).
 */
public record DashboardResponse(
        @NotNull String timezone,
        @NotNull LocalDate today,
        @NotNull LocalTime now,
        @NotNull LocalDate from,
        @NotNull LocalDate to,
        @NotNull FlowResponse flow,
        @NotNull OutcomesResponse outcomes,
        @NotNull List<ProjectOutcomesResponse> projects,
        @NotNull PostponementsResponse postponements) {

    /** Mot ngay cua khoi 1 (S6). */
    public record DayResponse(@NotNull LocalDate date, @NotNull Integer done, @NotNull Integer created) {
    }

    /** Khoi 1 (S6): net = created - done - cancelled (duong la viec ton tang). */
    public record FlowResponse(
            @NotNull List<DayResponse> days,
            @NotNull Integer created,
            @NotNull Integer done,
            @NotNull Integer cancelled,
            @NotNull Integer net,
            @NotNull Integer openNow,
            @NotNull Integer openInClosedBlocks) {
    }

    /**
     * Khoi 2 (S7). denominator = dung han (ca hai) + tre + con mo qua han + huy sau han. onTimeRate, strictOnTimeRate la
     * phan tram, rong khi denominator duoi minSample (S10).
     */
    public record OutcomesResponse(
            @NotNull Integer onTimeNotPostponed,
            @NotNull Integer onTimePostponed,
            @NotNull Integer late,
            @NotNull Integer overdueOpen,
            @NotNull Integer cancelledAfterDue,
            @NotNull Integer cancelledBeforeDue,
            @NotNull Integer notYetDue,
            @NotNull Integer denominator,
            Integer onTimeRate,
            Integer strictOnTimeRate,
            @NotNull Integer minSample) {

        static OutcomesResponse from(DashboardRules.Outcomes outcomes) {
            return new OutcomesResponse(
                    outcomes.onTimeNotPostponed(),
                    outcomes.onTimePostponed(),
                    outcomes.late(),
                    outcomes.overdueOpen(),
                    outcomes.cancelledAfterDue(),
                    outcomes.cancelledBeforeDue(),
                    outcomes.notYetDue(),
                    outcomes.denominator(),
                    outcomes.onTimeRate(),
                    outcomes.strictOnTimeRate(),
                    DashboardRules.MIN_SAMPLE);
        }
    }

    /** Mot dong cua bang theo Project (S8). projectId, projectName rong la Inbox; projectClosed khi khong ACTIVE. */
    public record ProjectOutcomesResponse(
            Long projectId,
            String projectName,
            @NotNull Boolean projectClosed,
            @NotNull OutcomesResponse outcomes) {
    }

    /** Mot task bi doi nhieu (S9); parentTitle khi la subtask. */
    public record PostponedTaskResponse(
            @NotNull Long taskId, @NotNull String title, String parentTitle, @NotNull Integer count) {
    }

    /** Khoi 3 (S9). */
    public record PostponementsResponse(
            @NotNull Integer count, @NotNull Integer tasks, @NotNull List<PostponedTaskResponse> top) {
    }
}
