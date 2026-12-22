package io.github.vitrasan.integracao.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("Validação do apontamento")
class ApontamentoTest {

    private static final LocalDate HOJE = LocalDate.parse("2026-03-10");

    private static Map<String, Object> valido() {
        return new HashMap<>(Map.of(
                "ordem", "OP000123",
                "vin", "9BWZZZ377VT004251",
                "modelo", "SUV-M",
                "quantidade", 1,
                "custo", new BigDecimal("85230.5"),
                "situacao_veiculo", "PRODUZIDO",
                "data_producao", "2026-03-10",
                "hora_producao", "19:25"));
    }

    @Test
    @DisplayName("aceita apontamento válido")
    void aceita() {
        Apontamento a = Apontamento.de(valido(), HOJE);
        assertThat(a.quantidade()).isEqualTo(1);
        assertThat(a.custo()).isEqualTo("85230.5");
        assertThat(a.horaProducao()).hasToString("19:25");
    }

    @Test
    @DisplayName("situacao_veiculo é opcional na entrada (é cobrada no processamento)")
    void situacaoOpcional() {
        Map<String, Object> dados = valido();
        dados.remove("situacao_veiculo");
        assertThat(Apontamento.de(dados, HOJE).situacaoVeiculo()).isEmpty();
    }

    @Test
    @DisplayName("custo zero é aceito na entrada (é cobrado no processamento)")
    void custoZero() {
        Map<String, Object> dados = valido();
        dados.put("custo", 0);
        assertThat(Apontamento.erros(dados, HOJE)).isEmpty();
    }

    @Test
    @DisplayName("acumula todos os erros de um corpo vazio")
    void corpoVazio() {
        Recusa recusa = catchThrowableOfType(Recusa.class, () -> Apontamento.de(Map.of(), HOJE));
        assertThat(recusa.erros()).hasSize(7);
    }

    static Stream<Arguments> invalidos() {
        return Stream.of(
                Arguments.of("ordem", "OP12345", "ordem"),
                Arguments.of("ordem", "op000123", "ordem"),
                Arguments.of("quantidade", 0, "quantidade"),
                Arguments.of("quantidade", new BigDecimal("1.5"), "quantidade"),
                Arguments.of("quantidade", "1", "quantidade"),
                Arguments.of("quantidade", 3_000_000_000L, "quantidade"),
                Arguments.of("custo", new BigDecimal("-0.01"), "custo"),
                Arguments.of("custo", "100", "custo"),
                Arguments.of("custo", null, "custo"),
                Arguments.of("custo", new BigDecimal("0.00001"), "casas decimais"),
                Arguments.of("custo", new BigDecimal("1e999999"), "dígitos inteiros"),
                Arguments.of("modelo", "   ", "modelo"),
                Arguments.of("situacao_veiculo", 1, "situacao_veiculo"),
                Arguments.of("data_producao", "2026-03-11", "futura"),
                Arguments.of("hora_producao", "25:00", "hora_producao"));
    }

    @ParameterizedTest(name = "rejeita {0} = {1}")
    @MethodSource("invalidos")
    @DisplayName("rejeita campo inválido")
    void rejeita(String campo, Object valor, String trecho) {
        Map<String, Object> dados = valido();
        dados.put(campo, valor);
        List<String> erros = Apontamento.erros(dados, HOJE);
        assertThat(erros).singleElement().asString().contains(trecho);
    }
}
