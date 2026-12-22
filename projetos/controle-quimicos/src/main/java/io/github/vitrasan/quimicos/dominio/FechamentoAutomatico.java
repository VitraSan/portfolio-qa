package io.github.vitrasan.quimicos.dominio;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Uma requisição PENDENTE é considerada ATENDIDA quando o ERP registra entregas do produto para a
 * produção (PRD), feitas a partir da abertura, que somam ao menos a quantidade pedida.
 *
 * <p>Cada entrega é consumida uma única vez, na ordem de abertura das requisições. O consumo faz parte
 * do resultado porque precisa ser gravado: sem isso, a rodada seguinte vê a mesma entrega livre (BUG-003).
 */
public final class FechamentoAutomatico {

    public record Consumo(long movimentacaoId, BigDecimal quantidade) { }

    public record Fechamento(long requisicaoId, List<Consumo> consumos) { }

    private FechamentoAutomatico() {
    }

    public static List<Fechamento> calcular(List<Requisicao> requisicoes, List<Movimentacao> movimentacoes) {
        List<Movimentacao> entregas = movimentacoes.stream()
                .filter(m -> Local.PRODUCAO.equals(m.localDestino()))
                .sorted(Comparator.comparing(Movimentacao::data).thenComparing(Movimentacao::id))
                .toList();
        Map<Long, BigDecimal> disponivel = new HashMap<>();
        entregas.forEach(m -> disponivel.put(m.id(), m.disponivel()));

        List<Fechamento> fechamentos = new ArrayList<>();
        requisicoes.stream()
                .filter(r -> r.status() == StatusRequisicao.PENDENTE)
                .sorted(Comparator.comparing(Requisicao::criadaEm).thenComparing(Requisicao::id))
                .forEach(r -> {
                    List<Consumo> consumos = consumir(r, entregas, disponivel);
                    if (!consumos.isEmpty()) {
                        fechamentos.add(new Fechamento(r.id(), consumos));
                    }
                });
        return fechamentos;
    }

    /** Vazio, e sem mexer no disponível, quando as entregas não cobrem o pedido inteiro. */
    private static List<Consumo> consumir(Requisicao r, List<Movimentacao> entregas, Map<Long, BigDecimal> disponivel) {
        List<Consumo> consumos = new ArrayList<>();
        BigDecimal restante = r.quantidade();
        for (Movimentacao m : entregas) {
            boolean serve = m.produtoId() == r.produtoId() && !m.data().isBefore(r.criadaEm());
            BigDecimal usar = serve ? disponivel.get(m.id()).min(restante) : BigDecimal.ZERO;
            if (usar.signum() > 0) {
                consumos.add(new Consumo(m.id(), usar));
                restante = restante.subtract(usar);
            }
        }
        if (restante.signum() > 0) {
            return List.of();
        }
        consumos.forEach(c -> disponivel.merge(c.movimentacaoId(), c.quantidade(), BigDecimal::subtract));
        return consumos;
    }
}
