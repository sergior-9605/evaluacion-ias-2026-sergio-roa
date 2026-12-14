package com.ias.evaluacion.support;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.Clock;

/** Contexto completo con H2 (modo PostgreSQL), Flyway con los datos de §4.1 y reloj fijo en 2026-11-19 10:00. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@AutoConfigureMockMvc
@Import(IntegrationTest.FixedClockConfig.class)
public @interface IntegrationTest {

    @TestConfiguration
    class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return TestData.REFERENCE_CLOCK;
        }
    }
}
