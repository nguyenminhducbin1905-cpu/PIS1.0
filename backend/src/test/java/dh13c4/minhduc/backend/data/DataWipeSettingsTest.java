package dh13c4.minhduc.backend.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Cong tac Xoa toan bo (SRS D7): bat ma thieu hoac sai ten moi truong thi app khong khoi dong. */
class DataWipeSettingsTest {

    @Test
    void offNeedsNoNameAndHidesIt() {
        DataWipeSettings settings = new DataWipeSettings(false, "dev");
        assertThat(settings.enabled()).isFalse();
        assertThat(settings.instanceName()).isNull();
        assertThat(new DataWipeSettings(false, "").enabled()).isFalse();
    }

    @Test
    void onWithAValidNameKeepsIt() {
        DataWipeSettings settings = new DataWipeSettings(true, " server ");
        assertThat(settings.enabled()).isTrue();
        assertThat(settings.instanceName()).isEqualTo("server");
        assertThat(new DataWipeSettings(true, "pis-dev-2").instanceName()).isEqualTo("pis-dev-2");
    }

    @Test
    void onWithoutAProperNameStopsTheApp() {
        for (String bad : new String[] {"", " ", null, "x", "Server", "máy-chủ", "dev server", "a".repeat(21)}) {
            assertThatThrownBy(() -> new DataWipeSettings(true, bad))
                    .as("ten '%s'", bad)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("APP_INSTANCE_NAME");
        }
    }
}
