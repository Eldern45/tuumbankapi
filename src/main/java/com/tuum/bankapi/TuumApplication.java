package com.tuum.bankapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TuumApplication {

    public static void main(String[] args) {
        SpringApplication.run(TuumApplication.class, args);
    }

}
