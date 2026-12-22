package io.github.vitrasan.integracao.dominio;

import static io.github.vitrasan.integracao.dominio.Processamento.CUSTO_ZERO;
import static io.github.vitrasan.integracao.dominio.Processamento.SITUACAO_VAZIA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import io.github.vitrasan.integracao.dominio.Recusa.Tipo;
import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Processamento e correção")
class ProcessamentoECorrecaoTest {

    @Test
    @DisplayName("integra registro com custo e situação")
    void integra() {
        Processamento p = Processamento.avaliar(BigDecimal.TEN, "PRODUZIDO");
        assertThat(p.status()).isEqualTo(StatusIntegracao.INTEGRADO);
        assertThat(p.motivos()).isEmpty();
    }

    @Test
    @DisplayName("custo zero gera erro")
    void custoZero() {
        assertThat(Processamento.avaliar(new BigDecimal("0.00"), "PRODUZIDO").motivos()).containsExactly(CUSTO_ZERO);
    }

    @ParameterizedTest(name = "situação vazia ({0}) gera erro")
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("situação vazia gera erro")
    void situacaoVazia(String situacao) {
        assertThat(Processamento.avaliar(BigDecimal.TEN, situacao).motivos()).containsExactly(SITUACAO_VAZIA);
    }

    @Test
    @DisplayName("acumula os dois motivos")
    void doisMotivos() {
        Processamento p = Processamento.avaliar(BigDecimal.ZERO, "");
        assertThat(p.status()).isEqualTo(StatusIntegracao.ERRO);
        assertThat(p.motivos()).containsExactly(CUSTO_ZERO, SITUACAO_VAZIA);
    }

    @Test
    @DisplayName("permite corrigir custo e situação")
    void corrige() {
        Correcao c = Correcao.de(Map.of("custo", 100, "situacao_veiculo", " PRODUZIDO "), StatusIntegracao.ERRO);
        assertThat(c.custo()).contains(new BigDecimal("100"));
        assertThat(c.situacaoVeiculo()).contains("PRODUZIDO");
    }

    static Stream<Arguments> recusadas() {
        return Stream.of(
                Arguments.of(StatusIntegracao.INTEGRADO, Map.of("custo", 1), Tipo.CONFLITO),
                Arguments.of(StatusIntegracao.ERRO, Map.of(), Tipo.DADOS_INVALIDOS),
                Arguments.of(StatusIntegracao.ERRO, Map.of("vin", "X"), Tipo.DADOS_INVALIDOS),
                Arguments.of(StatusIntegracao.ERRO, Map.of("custo", -1), Tipo.DADOS_INVALIDOS),
                Arguments.of(StatusIntegracao.ERRO, Map.of("custo", "10"), Tipo.DADOS_INVALIDOS),
                Arguments.of(StatusIntegracao.ERRO, Map.of("custo", new BigDecimal("1e999999")), Tipo.DADOS_INVALIDOS),
                Arguments.of(StatusIntegracao.ERRO, Map.of("situacao_veiculo", 1), Tipo.DADOS_INVALIDOS));
    }

    @ParameterizedTest(name = "registro {0} + {1} => {2}")
    @MethodSource("recusadas")
    @DisplayName("recusa correção inválida")
    void recusa(StatusIntegracao status, Map<String, Object> alteracoes, Tipo tipo) {
        Recusa recusa = catchThrowableOfType(Recusa.class, () -> Correcao.de(alteracoes, status));
        assertThat(recusa.tipo()).isEqualTo(tipo);
    }
}
