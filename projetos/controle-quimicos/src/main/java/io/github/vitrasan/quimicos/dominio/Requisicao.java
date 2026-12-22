package io.github.vitrasan.quimicos.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Datas em UTC. */
public record Requisicao(
        long id,
        long produtoId,
        BigDecimal quantidade,
        StatusRequisicao status,
        LocalDateTime criadaEm) {
}
