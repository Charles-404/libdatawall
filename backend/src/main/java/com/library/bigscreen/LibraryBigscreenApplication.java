package com.library.bigscreen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class LibraryBigscreenApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryBigscreenApplication.class, args);
    }
}
