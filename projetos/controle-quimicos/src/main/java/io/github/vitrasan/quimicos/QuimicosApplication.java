package io.github.vitrasan.quimicos;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class QuimicosApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuimicosApplication.class, args);
    }

    /** Relógio injetável: os testes controlam validade e horário de abertura. */
    @Bean
    Clock relogio(@Value("${quimicos.fuso:America/Sao_Paulo}") ZoneId fuso) {
        return Clock.system(fuso);
    }
}
