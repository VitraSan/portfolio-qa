package io.github.vitrasan.caca;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vitrasan.caca.regra.Apontamento;
import io.github.vitrasan.caca.regra.Regra;
import io.github.vitrasan.caca.regra.Resultado;
import io.github.vitrasan.caca.regra.Resultado.Situacao;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** A versão correta precisa estar correta: é ela que decide se o jogador acertou. */
class RegraTest {

    private static Resultado calcular(String inicio, String fim, int boas, int refugo, int meta) {
        return new Regra().calcular(new Apontamento(LocalDate.of(2026, 1, 1), LocalTime.parse(inicio), LocalTime.parse(fim), boas, refugo, meta));
    }

    @ParameterizedTest
    @CsvSource({"05:59,3,2025-12-31", "06:00,1,2026-01-01", "13:59,1,2026-01-01", "14:00,2,2026-01-01", "21:59,2,2026-01-01",
        "22:00,3,2026-01-01", "00:00,3,2025-12-31"})
    @DisplayName("turno e dia nas trocas, com virada de ano")
    void turnos(String inicio, int turno, LocalDate dia) {
        Resultado r = calcular(inicio, LocalTime.parse(inicio).plusHours(1).toString(), 1, 0, 1);
        assertThat(r.turno()).isEqualTo(turno);
        assertThat(r.diaDeProducao()).isEqualTo(dia);
        assertThat(r.minutos()).isEqualTo(60);
    }

    @ParameterizedTest
    @CsvSource({"98,2,OK,2.0", "97999,2001,ATENCAO,2.0", "95,5,ATENCAO,5.0", "94999,5001,PARAR,5.0", "0,1,PARAR,100.0", "0,0,OK,0.0"})
    @DisplayName("situação nos limites e logo depois deles")
    void situacoes(int boas, int refugo, Situacao situacao, String porCento) {
        Resultado r = calcular("08:00", "09:00", boas, refugo, 1);
        assertThat(r.situacao()).isEqualTo(situacao);
        assertThat(r.refugoPorCento()).isEqualByComparingTo(porCento);
    }

    @Test
    @DisplayName("recusa mais de 8 horas, fim igual ao início e cada campo negativo")
    void recusas() {
        assertThat(calcular("08:00", "16:00", 1, 0, 1).recusa()).isNull();
        assertThat(calcular("08:00", "16:01", 1, 0, 1).recusa()).contains("8 horas");
        assertThat(calcular("08:00", "08:00", 1, 0, 1).recusa()).contains("diferente do início");
        assertThat(calcular("08:00", "09:00", -1, 0, 1).recusa()).contains("negativas");
        assertThat(calcular("08:00", "09:00", 0, -1, 1).recusa()).contains("negativas");
        assertThat(calcular("08:00", "09:00", 0, 0, -1).recusa()).contains("negativas");
    }
}
