package com.example.threadtrace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ThreadtraceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ThreadtraceApplication.class, args);
    }
}