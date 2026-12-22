package io.github.vitrasan.integracao.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Leitura dos campos")
class CamposTest {

    @ParameterizedTest(name = "aceita {0}")
    @ValueSource(strings = {"9BWZZZ377VT004251", "LVVDB11B0ME000001"})
    @DisplayName("aceita VIN válido")
    void vinValido(String vin) {
        assertThat(Campos.vinValido(vin)).isTrue();
    }

    @ParameterizedTest(name = "rejeita VIN com {0}")
    @CsvSource({
        "16 caracteres,  9BWZZZ377VT00425",
        "18 caracteres,  9BWZZZ377VT0042511",
        "letra I,        9BWZZZ377VT00425I",
        "letra O,        9BWZZZ377VT00425O",
        "letra Q,        9BWZZZ377VT00425Q",
        "minúsculas,     9bwzzz377vt004251",
        "espaço no fim,  '9BWZZZ377VT00425 '",
    })
    @DisplayName("rejeita VIN inválido")
    void vinInvalido(String caso, String vin) {
        assertThat(Campos.vinValido(vin)).isFalse();
    }

    @Test
    @DisplayName("rejeita VIN enviado como número")
    void vinNumerico() {
        assertThat(Campos.vinValido(12345678901234567L)).isFalse();
    }

    @ParameterizedTest(name = "{0} => {1}")
    @CsvSource({
        "2026-02-28, true",
        "2024-02-29, true",  // ano bissexto
        "2026-02-29, false", // não bissexto
        "2026-13-01, false",
        "2026-3-10,  false",
        "10/03/2026, false",
    })
    @DisplayName("data válida")
    void data(String data, boolean valida) {
        assertThat(Campos.data(data).isPresent()).isEqualTo(valida);
    }

    // Regressão BUG-001: hora que já vinha com ":" era exibida como "19::2"
    @Test
    @DisplayName("[BUG-001] mantém a hora que já chega como HH:MM")
    void horaComDoisPontos() {
        assertThat(Campos.hora("19:25")).contains(LocalTime.of(19, 25));
    }

    @Test
    @DisplayName("[BUG-001] insere os dois-pontos quando chega como HHMM")
    void horaSemDoisPontos() {
        assertThat(Campos.hora("1925")).contains(LocalTime.of(19, 25));
    }

    @ParameterizedTest(name = "valor limite \"{0}\" => {1}")
    @CsvSource({"00:00, 00:00", "23:59, 23:59", "' 0705 ', 07:05"})
    @DisplayName("hora nos valores limite")
    void horaLimite(String entrada, LocalTime esperada) {
        assertThat(Campos.hora(entrada)).contains(esperada);
    }

    @ParameterizedTest(name = "rejeita \"{0}\"")
    @NullSource
    @ValueSource(strings = {"24:00", "23:60", "7:05", "19::25", "19-25", ""})
    @DisplayName("hora inválida")
    void horaInvalida(String entrada) {
        assertThat(Campos.hora(entrada)).isEmpty();
    }
}
