package com.svava.pricing;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Entry point of the pricing service. */
@SpringBootApplication
public class PricingApplication {

    /** Starts the service. */
    public static void main(String[] args) {
        SpringApplication.run(PricingApplication.class, args);
    }

    /** Injected clock (UTC) so tests can control time. Business code never calls Instant.now(). */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
