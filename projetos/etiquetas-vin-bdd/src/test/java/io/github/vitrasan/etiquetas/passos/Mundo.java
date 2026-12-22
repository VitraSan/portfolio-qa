package io.github.vitrasan.etiquetas.passos;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vitrasan.etiquetas.dominio.SistemaEtiquetas;
import io.github.vitrasan.etiquetas.passos.Driver.Resposta;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Estado de um cenário. O Cucumber cria um novo a cada cenário. */
public class Mundo {

    /** Nenhuma regra depende da hora real da máquina. */
    static final class RelogioFalso extends Clock {
        private volatile Instant agora = Instant.parse("2026-10-09T11:00:00Z");

        void definir(LocalDate dia) {
            agora = dia.atTime(11, 0).toInstant(ZoneOffset.UTC);
        }

        @Override
        public Instant instant() {
            return agora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }

    final RelogioFalso relogio = new RelogioFalso();
    private final SistemaEtiquetas sistema = new SistemaEtiquetas(relogio);
    private Driver driver;
    Resposta resposta;

    public SistemaEtiquetas sistema() {
        return sistema;
    }

    /** Chamado pelo gancho da camada que está sendo testada. */
    public void usar(Driver driver) {
        this.driver = driver;
    }

    Driver driver() {
        return driver;
    }

    /** Passos de preparação (Dado) não podem falhar em silêncio. */
    static void preparar(Resposta r, String descricao) {
        assertThat(r.aceita()).as("falha ao preparar \"%s\": %s", descricao, r.corpo().prettify()).isTrue();
    }
}
