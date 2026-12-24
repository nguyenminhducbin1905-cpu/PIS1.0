package dh13c4.minhduc.backend.common;

import dh13c4.minhduc.backend.instance.InstanceName;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class TimeConfig {

    /**
     * Dong ho dung chung de dong dau completed_at, cancelled_at...; test co the thay bang dong ho co dinh.
     *
     * <p>app.fixed-clock giu "bay gio" dung yen cho ban thuc nghiem (application-exp.properties), vi dap an cua bo cau
     * hoi tinh theo dung mot moc (SRS H8). Ban that thi cam: nhac viec se khong bao gio toi gio.
     */
    @Bean
    Clock clock(@Value("${app.fixed-clock}") String fixedAt, InstanceName instance) {
        if (fixedAt.isBlank()) {
            return Clock.systemUTC();
        }
        if (instance.isServer()) {
            throw new IllegalStateException(
                    "app.fixed-clock chi danh cho ban thuc nghiem, khong duoc dat tren may chu (SRS H8)");
        }
        Clock fixed = Clock.fixed(OffsetDateTime.parse(fixedAt.trim()).toInstant(), ZoneOffset.UTC);
        log.warn("DONG HO DUNG YEN o {} (SRS H8): chi dung cho ban thuc nghiem", fixed.instant());
        return fixed;
    }
}
