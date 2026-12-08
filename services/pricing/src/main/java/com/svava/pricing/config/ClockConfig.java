package com.svava.pricing.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provides the injected clock. Business code never calls {@code Instant.now()}; tests replace this bean. */
@Configuration
public class ClockConfig {

    /**
     * The UTC system clock.
     *
     * @return a clock whose zone is UTC
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
