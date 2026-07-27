package com.placementradar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PlacementRadarApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlacementRadarApplication.class, args);
    }
}
