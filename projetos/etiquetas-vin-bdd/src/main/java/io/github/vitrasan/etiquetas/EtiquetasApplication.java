package io.github.vitrasan.etiquetas;

import io.github.vitrasan.etiquetas.dominio.Perfil;
import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas;
import java.math.BigDecimal;
import java.time.Clock;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class EtiquetasApplication {

    public static void main(String[] args) {
        SpringApplication.run(EtiquetasApplication.class, args);
    }

    @Bean
    SistemaEtiquetas sistema() {
        return new SistemaEtiquetas(Clock.systemDefaultZone());
    }

    /** Dados fictícios para explorar a API localmente. */
    @Bean
    @ConditionalOnBooleanProperty(name = "etiquetas.exemplo", matchIfMissing = true)
    ApplicationRunner dadosDeExemplo(SistemaEtiquetas sistema) {
        return args -> {
            sistema.cadastrarUsuario("operador", Perfil.OPERADOR);
            sistema.cadastrarUsuario("admin", Perfil.ADMIN);
            sistema.cadastrarUsuario("estoque", Perfil.ESTOQUE);
            sistema.registrarContagem(BigDecimal.valueOf(400), "estoque");
            sistema.cadastrarVeiculo("9ZZBA11A0T0000001", "SUV-M", 2026);
            sistema.cadastrarVeiculo("9ZZCB22B0T0000002", "SEDAN-C", 2026);
        };
    }
}
