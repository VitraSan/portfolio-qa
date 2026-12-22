package io.github.vitrasan.quimicos;

import io.github.vitrasan.quimicos.dominio.StatusRequisicao;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Requisição com os dados do produto, no formato da tela. Datas em UTC. */
public record DetalheRequisicao(
        long id,
        long produtoId,
        String codigo,
        String descricao,
        String unidade,
        BigDecimal quantidade,
        String solicitante,
        String setor,
        StatusRequisicao status,
        LocalDateTime criadaEm,
        LocalDateTime atendidaEm,
        LocalDateTime canceladaEm,
        String motivoCancelamento) {
}
