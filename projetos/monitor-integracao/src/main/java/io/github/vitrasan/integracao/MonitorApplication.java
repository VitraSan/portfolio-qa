package io.github.vitrasan.integracao;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(MonitorApplication.class, args);
    }

    /** O fuso decide o que é "data futura". */
    @Bean
    Clock relogio(@Value("${monitor.fuso:America/Sao_Paulo}") ZoneId fuso) {
        return Clock.system(fuso);
    }
}
