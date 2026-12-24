package dh13c4.minhduc.backend.data;

import dh13c4.minhduc.backend.instance.InstanceName;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Cong tac Xoa toan bo (SRS D7). Mac dinh TAT ngay trong application.properties (thieu bien thi roi ve phia an toan).
 * Dang bat thi ghi WARN luc khoi dong, kem ten moi truong ma nguoi dung phai go lai de xac nhan.
 */
@Slf4j
@Component
public class DataWipeSettings {

    private final boolean enabled;
    private final String instanceName;

    public DataWipeSettings(@Value("${app.data.wipe-enabled}") boolean enabled, InstanceName instance) {
        this.enabled = enabled;
        this.instanceName = enabled ? instance.value() : null;
        if (enabled) {
            log.warn("Xoa toan bo DANG BAT tren moi truong '{}' (SRS D7). Ban that chi bat tam, xong thi tat.", instanceName);
        }
    }

    public boolean enabled() {
        return enabled;
    }

    /** Ten moi truong khi dang bat; null khi tat. */
    public String instanceName() {
        return instanceName;
    }
}
