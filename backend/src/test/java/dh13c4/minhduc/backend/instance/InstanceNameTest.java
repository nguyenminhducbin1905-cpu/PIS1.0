package dh13c4.minhduc.backend.instance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Ten moi truong (SRS D7): khong dat gi cung phai co nhan, chi ban that moi khong co. */
class InstanceNameTest {

    @Test
    void anUnnamedCopyIsLabelledDev() {
        assertThat(new InstanceName("").label()).isEqualTo("dev");
        assertThat(new InstanceName("  ").value()).isEqualTo("dev");
    }

    @Test
    void onlyTheServerHasNoLabel() {
        assertThat(new InstanceName(" server ").value()).isEqualTo("server");
        assertThat(new InstanceName("server").label()).isNull();
        assertThat(new InstanceName("server-2").label()).isEqualTo("server-2");
        assertThat(new InstanceName("pis-dev-2").label()).isEqualTo("pis-dev-2");
    }

    @Test
    void anImproperNameStopsTheApp() {
        for (String bad : new String[] {"x", "Server", "máy-chủ", "dev server", "a".repeat(21)}) {
            assertThatThrownBy(() -> new InstanceName(bad))
                    .as("ten '%s'", bad)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("APP_INSTANCE_NAME");
        }
    }
}
