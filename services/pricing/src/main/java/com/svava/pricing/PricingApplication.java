package com.svava.pricing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point of the pricing service. */
@SpringBootApplication
public class PricingApplication {

    /** Starts the service. */
    public static void main(String[] args) {
        SpringApplication.run(PricingApplication.class, args);
    }
}
