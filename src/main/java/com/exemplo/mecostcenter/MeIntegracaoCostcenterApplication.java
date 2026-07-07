package com.exemplo.mecostcenter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MeIntegracaoCostcenterApplication {
    public static void main(String[] args) {
        SpringApplication.run(MeIntegracaoCostcenterApplication.class, args);
    }
}
