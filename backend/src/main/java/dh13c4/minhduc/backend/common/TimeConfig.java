package dh13c4.minhduc.backend.common;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    /** Dong ho dung chung de dong dau completed_at, cancelled_at...; test co the thay bang dong ho co dinh. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
