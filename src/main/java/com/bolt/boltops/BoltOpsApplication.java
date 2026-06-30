package com.bolt.boltops;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BoltOpsApplication {

    public static void main(String[] args) {
        SpringApplication.run(BoltOpsApplication.class, args);
    }

}
