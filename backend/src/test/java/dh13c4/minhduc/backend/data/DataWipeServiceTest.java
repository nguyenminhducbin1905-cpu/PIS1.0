package dh13c4.minhduc.backend.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dh13c4.minhduc.backend.instance.InstanceName;
import dh13c4.minhduc.backend.reminder.TelegramNotificationSender;
import org.junit.jupiter.api.Test;

/**
 * Thu tu kiem cua Xoa toan bo (SRS D8), khong can CSDL: kho tai khoan, bo bam mat khau, JdbcTemplate va RecentTalk de null, nen
 * neu service cham toi chung truoc khi tu choi thi test do vi NullPointerException.
 */
class DataWipeServiceTest {

    @Test
    void offRefusesBeforeLookingAtTheNameOrThePassword() {
        DataWipeService service =
                new DataWipeService(new DataWipeSettings(false, new InstanceName("")), null, null, null, null);

        assertThatThrownBy(() -> service.wipe("chu", "sai", "sai"))
                .isInstanceOfSatisfying(DataWipeRejectedException.class,
                        error -> assertThat(error.code()).isEqualTo(WipeRejection.WIPE_DISABLED));
        assertThat(WipeRejection.WIPE_DISABLED.status().value()).isEqualTo(409);
    }

    @Test
    void aWrongNameIsRefusedBeforeThePasswordIsChecked() {
        DataWipeService service =
                new DataWipeService(new DataWipeSettings(true, new InstanceName("server")), null, null, null, null);

        for (String name : new String[] {"dev", "Server", "server ", ""}) {
            assertThatThrownBy(() -> service.wipe("chu", "sai", name))
                    .as("ten '%s'", name)
                    .isInstanceOfSatisfying(DataWipeRejectedException.class,
                            error -> assertThat(error.code()).isEqualTo(WipeRejection.CONFIRMATION_MISMATCH));
        }
        assertThat(WipeRejection.CONFIRMATION_MISMATCH.status().value()).isEqualTo(400);
        assertThat(WipeRejection.PASSWORD_MISMATCH.status().value()).isEqualTo(400);
    }

    @Test
    void theRecheckWaitsLongerThanTheSlowestSend() {
        long slowest = TelegramNotificationSender.maxAttemptDuration().toSeconds();

        assertThat(DataWipeService.recheckAfterSeconds())
                .isEqualTo(slowest + DataWipeService.RECHECK_MARGIN.toSeconds())
                .isGreaterThan((int) slowest);
    }
}
