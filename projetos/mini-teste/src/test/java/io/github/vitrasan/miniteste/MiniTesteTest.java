package io.github.vitrasan.miniteste;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Testes do harness, com o JUnit como juiz independente. */
class MiniTesteTest {

    @Test
    @DisplayName("igual passa para valores exatamente iguais")
    void iguais() {
        Verifica.igual(Map.of("a", Arrays.asList(1, "x", null)), Map.of("a", Arrays.asList(1, "x", null)));
        Verifica.igual(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-01"));
        Verifica.igual(new int[][] {{1, 2}, {3}}, new int[][] {{1, 2}, {3}});
        Verifica.igual(null, null);
    }

    static Stream<Arguments> quaseIguais() {
        Map<String, Object> comNulo = new HashMap<>(Map.of("a", 1));
        comNulo.put("b", null);
        return Stream.of(
                Arguments.of(1, "1"),
                Arguments.of(1, 1L),
                Arguments.of(0, false),
                Arguments.of("", null),
                Arguments.of(0.0, -0.0),
                Arguments.of(new BigDecimal("1.0"), new BigDecimal("1.00")),
                Arguments.of(List.of(1), List.of("1")),
                Arguments.of(new int[] {1}, new int[] {2}),
                Arguments.of(Map.of("a", 1), comNulo),
                Arguments.of("ABC ", "ABC"),
                Arguments.of("1º", "1°"));
    }

    @ParameterizedTest(name = "{0} vs {1}")
    @MethodSource("quaseIguais")
    @DisplayName("igual FALHA em todos os casos que um == frouxo deixaria passar")
    void quaseIguaisFalham(Object a, Object b) {
        assertThatExceptionOfType(TesteFalhou.class).isThrownBy(() -> Verifica.igual(a, b));
        assertThatExceptionOfType(TesteFalhou.class).isThrownBy(() -> Verifica.igual(b, a));
    }

    @Test
    @DisplayName("mensagem de falha aponta o caminho do valor diferente")
    void caminho() {
        assertThat(Diferenca.entre(Map.of("x", List.of(1, Map.of("y", 2))), Map.of("x", List.of(1, Map.of("y", 3)))))
                .contains("$.x[1].y: 2 ≠ 3");
    }

    @Test
    @DisplayName("verdadeiro falha com a mensagem informada")
    void verdadeiro() {
        Verifica.verdadeiro(true, "não aparece");
        assertThatExceptionOfType(TesteFalhou.class).isThrownBy(() -> Verifica.verdadeiro(false, "saldo negativo"))
                .withMessage("saldo negativo");
    }

    @Test
    @DisplayName("lanca falha quando a ação não lança, ou lança erro diferente")
    void lanca() {
        Verifica.lanca(() -> {
            throw new IllegalStateException("ORA-00911: caractere inválido");
        }, "ORA-00911");
        assertThatExceptionOfType(TesteFalhou.class).isThrownBy(() -> Verifica.lanca(() -> { }, "ORA-"));
        assertThatExceptionOfType(TesteFalhou.class).isThrownBy(() -> Verifica.lanca(() -> {
            throw new IllegalStateException("outro");
        }, "ORA-"));
    }

    @Test
    @DisplayName("suite continua depois de uma falha e conta certo")
    void continuaDepoisDaFalha() {
        Suite.Relatorio r = new Suite()
                .teste("passa", () -> Verifica.igual(2 + 2, 4))
                .teste("falha", () -> Verifica.igual(2 + 2, 5))
                .teste("quebra", () -> {
                    throw new UnsupportedOperationException("x");
                })
                .teste("passa depois", () -> Verifica.igual("ok", "ok"))
                .rodar();
        assertThat(r.passaram()).isEqualTo(2);
        assertThat(r.falharam()).isEqualTo(2);
        assertThat(r.resultados().get(1).erro()).contains("$: 4 ≠ 5");
        assertThat(r.resultados().get(2).erro()).contains("erro inesperado (UnsupportedOperationException): x");
        assertThat(r).asString().contains("FALHOU falha", "2 passaram, 2 falharam");
    }

    @Test
    @DisplayName("suite recusa nome de teste repetido")
    void nomeRepetido() {
        Suite s = new Suite().teste("a", () -> { });
        assertThatThrownBy(() -> s.teste("a", () -> { })).hasMessage("teste repetido: a");
    }

    // Limite conhecido: o harness não detecta teste sem verificação. Fica registrado para não haver surpresa.
    @Test
    @DisplayName("teste vazio ainda passa (limite documentado)")
    void testeVazio() {
        assertThat(new Suite().teste("vazio", () -> { }).rodar().passaram()).isEqualTo(1);
    }
}
