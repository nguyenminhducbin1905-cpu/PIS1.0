package dh13c4.minhduc.backend.instance;

import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Ten moi truong cua ban PIS dang chay (bien APP_INSTANCE_NAME, SRS D7). Chi ban that ten la {@link #SERVER}, do
 * deploy/docker-compose.prod.yml dat san; khong dat gi thi la "dev". Ban nao khong phai ban that thi ghi ten minh vao
 * moi tin Telegram va thanh dau trang web, de khong nham du lieu thu voi du lieu that.
 */
@Slf4j
@Component
public class InstanceName {

    static final String SERVER = "server";
    private static final String UNNAMED = "dev";
    private static final Pattern FORMAT = Pattern.compile("[a-z0-9-]{2,20}");

    private final String value;

    public InstanceName(@Value("${app.instance-name}") String configured) {
        value = configured.isBlank() ? UNNAMED : configured.trim();
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalStateException("APP_INSTANCE_NAME phai la chu thuong khong dau, so, gach ngang, 2 den 20"
                    + " ky tu (ban that la server, de trong la dev). Nhan: '" + configured + "'. SRS D7.");
        }
        log.info("Ten moi truong: {}", value);
    }

    public String value() {
        return value;
    }

    /** Ban that tren may chu. */
    public boolean isServer() {
        return value.equals(SERVER);
    }

    /** Nhan can hien cho nguoi dung; null o ban that. */
    public String label() {
        return isServer() ? null : value;
    }

    /** Phan mo dau moi tin Telegram, vi du "[dev] "; rong o ban that. */
    public String heading() {
        return isServer() ? "" : "[" + value + "] ";
    }
}
