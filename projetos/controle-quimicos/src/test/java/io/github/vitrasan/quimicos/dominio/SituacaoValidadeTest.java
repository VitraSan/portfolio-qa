package io.github.vitrasan.quimicos.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Situação de validade (análise de valor limite)")
class SituacaoValidadeTest {

    @ParameterizedTest(name = "validade {0} => {1} ({2})")
    @CsvSource({
        "2026-03-09, VENCIDO,  ontem",
        "2026-03-10, A_VENCER, vence hoje: ainda pode ser usado",
        "2026-04-09, A_VENCER, exatamente 30 dias",
        "2026-04-10, OK,       31 dias",
    })
    void situacao(LocalDate validade, SituacaoValidade esperada, String caso) {
        assertThat(SituacaoValidade.de(validade, LocalDate.parse("2026-03-10"))).isEqualTo(esperada);
    }
}
