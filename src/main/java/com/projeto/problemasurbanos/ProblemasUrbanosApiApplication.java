package com.projeto.problemasurbanos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ProblemasUrbanosApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProblemasUrbanosApiApplication.class, args);
    }
}
