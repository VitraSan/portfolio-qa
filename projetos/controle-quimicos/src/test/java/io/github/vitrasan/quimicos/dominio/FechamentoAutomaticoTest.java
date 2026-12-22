package io.github.vitrasan.quimicos.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vitrasan.quimicos.dominio.FechamentoAutomatico.Consumo;
import io.github.vitrasan.quimicos.dominio.FechamentoAutomatico.Fechamento;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Fechamento automático")
class FechamentoAutomaticoTest {

    private static final BigDecimal DEZ = BigDecimal.TEN;

    private static Requisicao req(long id, String criadaEm) {
        return req(id, criadaEm, StatusRequisicao.PENDENTE);
    }

    private static Requisicao req(long id, String criadaEm, StatusRequisicao status) {
        return new Requisicao(id, 1, DEZ, status, LocalDateTime.parse(criadaEm));
    }

    private static Movimentacao mov(long id, long produtoId, int quantidade, String data, String destino) {
        return new Movimentacao(id, produtoId, BigDecimal.valueOf(quantidade), BigDecimal.ZERO, destino, LocalDateTime.parse(data));
    }

    private static Movimentacao mov(long id, int quantidade, String data) {
        return mov(id, 1, quantidade, data, "PRD");
    }

    private static List<Long> fechadas(List<Requisicao> requisicoes, Movimentacao... movimentacoes) {
        return FechamentoAutomatico.calcular(requisicoes, List.of(movimentacoes)).stream().map(Fechamento::requisicaoId).toList();
    }

    private final List<Requisicao> umaDe10 = List.of(req(1, "2026-03-10T08:00"));

    @Test
    @DisplayName("fecha a requisição quando a entrega para a produção cobre a quantidade")
    void cobre() {
        assertThat(fechadas(umaDe10, mov(1, 10, "2026-03-10T09:00"))).containsExactly(1L);
    }

    @Test
    @DisplayName("soma entregas parciais")
    void parciais() {
        assertThat(fechadas(umaDe10, mov(1, 4, "2026-03-10T09:00"), mov(2, 6, "2026-03-10T10:00"))).containsExactly(1L);
    }

    @Test
    @DisplayName("não fecha enquanto a entrega for menor que o pedido")
    void menorQueOPedido() {
        assertThat(fechadas(umaDe10, mov(1, 9, "2026-03-10T09:00"))).isEmpty();
    }

    @Test
    @DisplayName("não usa entrega de outro produto")
    void outroProduto() {
        assertThat(fechadas(umaDe10, mov(1, 2, 10, "2026-03-10T09:00", "PRD"))).isEmpty();
    }

    @Test
    @DisplayName("uma mesma entrega não fecha duas requisições")
    void entregaUnica() {
        List<Requisicao> duas = List.of(req(1, "2026-03-10T08:00"), req(2, "2026-03-10T08:30"));
        assertThat(fechadas(duas, mov(1, 10, "2026-03-10T09:00"))).containsExactly(1L);
    }

    @Test
    @DisplayName("ignora requisições que não estão pendentes")
    void naoPendente() {
        assertThat(fechadas(List.of(req(1, "2026-03-10T08:00", StatusRequisicao.CANCELADA)), mov(1, 10, "2026-03-10T09:00"))).isEmpty();
    }

    // O filtro comparava o destino com QUI (almoxarifado) em vez de PRD (produção)
    @Test
    @DisplayName("[BUG-001] só considera movimentações com destino PRD")
    void bug001() {
        assertThat(fechadas(umaDe10, mov(1, 1, 10, "2026-03-10T09:00", "QUI"))).isEmpty();
    }

    // Entregas anteriores à abertura fechavam requisições novas
    @Test
    @DisplayName("[BUG-002] ignora entregas anteriores à abertura da requisição")
    void bug002() {
        assertThat(fechadas(umaDe10, mov(1, 10, "2026-03-09T15:00"))).isEmpty();
    }

    // O consumo não era gravado, e a rodada seguinte via a mesma entrega livre
    @Test
    @DisplayName("[BUG-003] informa o consumo e só usa o que sobrou da entrega")
    void bug003() {
        assertThat(FechamentoAutomatico.calcular(umaDe10, List.of(mov(7, 12, "2026-03-10T09:00"))))
                .containsExactly(new Fechamento(1, List.of(new Consumo(7, DEZ))));
        Movimentacao jaUsada = new Movimentacao(7, 1, BigDecimal.valueOf(12), DEZ, "PRD", LocalDateTime.parse("2026-03-10T09:00"));
        assertThat(fechadas(List.of(req(2, "2026-03-10T08:30")), jaUsada)).isEmpty();
    }
}
