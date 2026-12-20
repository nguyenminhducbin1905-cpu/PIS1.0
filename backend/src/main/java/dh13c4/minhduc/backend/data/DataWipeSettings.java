package dh13c4.minhduc.backend.data;

import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Cong tac Xoa toan bo (SRS D7). Mac dinh TAT ngay trong application.properties (thieu bien thi roi ve phia an toan).
 * Bat thi bat buoc co ten moi truong dung dang, khong thi app KHONG khoi dong; dang bat thi ghi WARN luc khoi dong.
 */
@Slf4j
@Component
public class DataWipeSettings {

    static final Pattern INSTANCE_NAME = Pattern.compile("[a-z0-9-]{2,20}");

    private final boolean enabled;
    private final String instanceName;

    public DataWipeSettings(
            @Value("${app.data.wipe-enabled}") boolean enabled,
            @Value("${app.instance-name}") String instanceName) {
        String name = instanceName == null ? "" : instanceName.trim();
        if (enabled && !INSTANCE_NAME.matcher(name).matches()) {
            throw new IllegalStateException("APP_DATA_WIPE_ENABLED=true can APP_INSTANCE_NAME: chu thuong khong dau, so,"
                    + " gach ngang, 2 den 20 ky tu (vi du dev, server). SRS D7.");
        }
        this.enabled = enabled;
        this.instanceName = enabled ? name : null;
        if (enabled) {
            log.warn("Xoa toan bo DANG BAT tren moi truong '{}' (SRS D7). Ban that chi bat tam, xong thi tat.", name);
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
