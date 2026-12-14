package com.ias.evaluacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class EvaluacionApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvaluacionApplication.class, args);
    }
}
