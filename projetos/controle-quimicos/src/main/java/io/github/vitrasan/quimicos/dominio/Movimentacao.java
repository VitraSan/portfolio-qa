package io.github.vitrasan.quimicos.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** @param consumido parte da entrega que já fechou outras requisições */
public record Movimentacao(
        long id,
        long produtoId,
        BigDecimal quantidade,
        BigDecimal consumido,
        String localDestino,
        LocalDateTime data) {

    BigDecimal disponivel() {
        return quantidade.subtract(consumido);
    }
}
