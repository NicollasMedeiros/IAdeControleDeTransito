package com.semaforo.ia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan(basePackages = {
        "com.semaforo.ia",
        "com.controller",
        "com.agent",
        "com.config",
        "com.simulation"
})
@EnableScheduling
@EnableAsync
public class SemaforoAiApplication {

    public static void main(String[] args) {
        SpringApplication.run(SemaforoAiApplication.class, args);
    }

}