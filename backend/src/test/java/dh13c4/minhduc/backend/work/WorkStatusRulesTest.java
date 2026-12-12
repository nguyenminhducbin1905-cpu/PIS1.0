package dh13c4.minhduc.backend.work;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.work.WorkStatusRules.State;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Test thuan cho luat chuyen trang thai Goal va Project (R8). */
class WorkStatusRulesTest {

    private static final Instant NOW = Instant.parse("2026-12-10T08:00:00Z");
    private static final Instant EARLIER = Instant.parse("2026-11-01T08:00:00Z");

    private static final State ACTIVE = new State(WorkStatus.ACTIVE, null);
    private static final State COMPLETED = new State(WorkStatus.COMPLETED, EARLIER);
    private static final State ARCHIVED_FROM_ACTIVE = new State(WorkStatus.ARCHIVED, null);
    private static final State ARCHIVED_FROM_COMPLETED = new State(WorkStatus.ARCHIVED, EARLIER);

    @Test
    void completeFromActiveStampsCompletedAt() {
        assertThat(WorkStatusRules.complete(ACTIVE, NOW)).isEqualTo(new State(WorkStatus.COMPLETED, NOW));
    }

    @Test
    void completeIsRejectedUnlessActive() {
        assertThatThrownBy(() -> WorkStatusRules.complete(COMPLETED, NOW))
                .isInstanceOf(WorkTransitionException.class);
        assertThatThrownBy(() -> WorkStatusRules.complete(ARCHIVED_FROM_ACTIVE, NOW))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void archiveFromActiveHasNoCompletedAt() {
        assertThat(WorkStatusRules.archive(ACTIVE)).isEqualTo(ARCHIVED_FROM_ACTIVE);
    }

    @Test
    void archiveFromCompletedKeepsCompletedAt() {
        assertThat(WorkStatusRules.archive(COMPLETED)).isEqualTo(ARCHIVED_FROM_COMPLETED);
    }

    @Test
    void archiveTwiceIsRejected() {
        assertThatThrownBy(() -> WorkStatusRules.archive(ARCHIVED_FROM_ACTIVE))
                .isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void restoreGoesBackToCompletedWhenItWasCompleted() {
        assertThat(WorkStatusRules.restore(ARCHIVED_FROM_COMPLETED)).isEqualTo(COMPLETED);
    }

    @Test
    void restoreGoesBackToActiveWhenItWasNeverCompleted() {
        assertThat(WorkStatusRules.restore(ARCHIVED_FROM_ACTIVE)).isEqualTo(ACTIVE);
    }

    @Test
    void restoreIsRejectedUnlessArchived() {
        assertThatThrownBy(() -> WorkStatusRules.restore(ACTIVE)).isInstanceOf(WorkTransitionException.class);
        assertThatThrownBy(() -> WorkStatusRules.restore(COMPLETED)).isInstanceOf(WorkTransitionException.class);
    }

    @Test
    void reopenClearsCompletedAt() {
        assertThat(WorkStatusRules.reopen(COMPLETED)).isEqualTo(ACTIVE);
    }

    @Test
    void reopenIsRejectedUnlessCompleted() {
        assertThatThrownBy(() -> WorkStatusRules.reopen(ACTIVE)).isInstanceOf(WorkTransitionException.class);
        // Tu ARCHIVED phai khoi phuc truoc roi moi mo lai.
        assertThatThrownBy(() -> WorkStatusRules.reopen(ARCHIVED_FROM_COMPLETED))
                .isInstanceOf(WorkTransitionException.class);
    }
}
