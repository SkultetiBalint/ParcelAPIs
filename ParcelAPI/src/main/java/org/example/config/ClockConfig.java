package org.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Központi óra. Minden időfüggő logika ezt használja, így a tesztekben az idő
 * rögzíthető (pl. lejárati határidő vizsgálata).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
