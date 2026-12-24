package dh13c4.minhduc.backend.data;

import static org.assertj.core.api.Assertions.assertThat;

import dh13c4.minhduc.backend.instance.InstanceName;
import org.junit.jupiter.api.Test;

/** Cong tac Xoa toan bo (SRS D7): chi noi ten moi truong khi dang bat. */
class DataWipeSettingsTest {

    @Test
    void offHidesTheName() {
        DataWipeSettings settings = new DataWipeSettings(false, new InstanceName("dev"));
        assertThat(settings.enabled()).isFalse();
        assertThat(settings.instanceName()).isNull();
    }

    @Test
    void onTellsTheNameToTypeBack() {
        DataWipeSettings settings = new DataWipeSettings(true, new InstanceName("server"));
        assertThat(settings.enabled()).isTrue();
        assertThat(settings.instanceName()).isEqualTo("server");
        assertThat(new DataWipeSettings(true, new InstanceName("")).instanceName()).isEqualTo("dev");
    }
}
