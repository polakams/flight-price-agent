package com.sarab.flightagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FlightPriceAgentApplication {
    public static void main(String[] args) {
        SpringApplication.run(FlightPriceAgentApplication.class, args);
    }
}
