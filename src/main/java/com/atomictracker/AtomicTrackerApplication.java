package com.atomictracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Atomic Tracker — entry point.
 *
 * Run with:  mvn spring-boot:run
 * Then open: http://localhost:8080
 */
@SpringBootApplication
public class AtomicTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtomicTrackerApplication.class, args);
    }
}
