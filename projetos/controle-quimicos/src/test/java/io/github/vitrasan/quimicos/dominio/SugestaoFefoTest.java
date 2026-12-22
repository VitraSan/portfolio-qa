package io.github.vitrasan.quimicos.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.tuple;

import io.github.vitrasan.quimicos.dominio.SugestaoFefo.Retirada;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Sugestão de lotes por FEFO")
class SugestaoFefoTest {

    private static final LocalDate HOJE = LocalDate.parse("2026-03-10");
    private static final List<Lote> LOTES = List.of(
            lote("C", "2026-09-01", "50", "QUI"),
            lote("A", "2026-03-01", "99", "QUI"), // vencido
            lote("B", "2026-03-20", "10", "QUI"),
            lote("D", "2026-03-15", "99", "PRD"), // fora do almoxarifado
            lote("E", "2026-03-12", "0", "QUI")); // sem saldo

    private static Lote lote(String nome, String validade, String saldo, String local) {
        return new Lote(0, 1, nome, LocalDate.parse(validade), new BigDecimal(saldo), local);
    }

    private static SugestaoFefo sugerir(String quantidade) {
        return SugestaoFefo.calcular(LOTES, new BigDecimal(quantidade), HOJE);
    }

    @Test
    @DisplayName("retira primeiro do lote que vence antes")
    void venceAntes() {
        SugestaoFefo s = sugerir("5");
        assertThat(s.suficiente()).isTrue();
        assertThat(s.retiradas()).containsExactly(new Retirada("B", new BigDecimal("5"), LocalDate.parse("2026-03-20")));
    }

    @Test
    @DisplayName("completa a quantidade com o próximo lote quando o primeiro não basta")
    void completaComProximo() {
        assertThat(sugerir("25").retiradas()).extracting(Retirada::lote, r -> r.quantidade().intValue())
                .containsExactly(tuple("B", 10), tuple("C", 15));
    }

    @Test
    @DisplayName("ignora lotes vencidos, sem saldo ou fora do almoxarifado")
    void ignoraInelegiveis() {
        assertThat(sugerir("60").retiradas()).extracting(Retirada::lote).containsExactly("B", "C");
    }

    @Test
    @DisplayName("informa quanto falta quando o saldo válido não é suficiente")
    void faltante() {
        SugestaoFefo s = sugerir("70");
        assertThat(s.suficiente()).isFalse();
        assertThat(s.faltante()).isEqualByComparingTo("10");
    }

    @Test
    @DisplayName("quantidade fracionada não acumula erro de arredondamento")
    void fracionada() {
        List<Lote> lotes = List.of(lote("A", "2026-04-01", "0.1", "QUI"), lote("B", "2026-04-02", "0.2", "QUI"));
        assertThat(SugestaoFefo.calcular(lotes, new BigDecimal("0.3"), HOJE).suficiente()).isTrue();
    }

    @ParameterizedTest
    @DisplayName("rejeita quantidade inválida")
    @ValueSource(strings = {"0", "-1"})
    void quantidadeInvalida(String quantidade) {
        assertThatIllegalArgumentException().isThrownBy(() -> sugerir(quantidade));
    }
}
