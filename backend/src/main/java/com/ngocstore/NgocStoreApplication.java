package com.ngocstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NgocStoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(NgocStoreApplication.class, args);
    }
}
