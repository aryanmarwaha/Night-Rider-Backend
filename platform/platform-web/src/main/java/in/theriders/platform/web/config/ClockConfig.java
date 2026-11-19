package in.theriders.platform.web.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** Single UTC clock used for all token, OTP and lifecycle timestamps. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
