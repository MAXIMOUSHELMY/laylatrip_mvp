package LaylaTrip.account;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

@Configuration
class AccountClock {
    @Bean Clock systemAccountClock() { return Clock.systemUTC(); }
}
