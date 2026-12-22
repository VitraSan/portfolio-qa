package io.github.vitrasan.integracao;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.vitrasan.integracao.dominio.StatusIntegracao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Registro da fila, no formato do contrato. {@code recebidoEm} e {@code processadoEm} em UTC. */
public record Integracao(
        long id,
        String ordem,
        String vin,
        String modelo,
        int quantidade,
        BigDecimal custo,
        String situacaoVeiculo,
        LocalDate dataProducao,
        @JsonFormat(pattern = "HH:mm") LocalTime horaProducao,
        StatusIntegracao status,
        String motivoErro,
        int tentativas,
        LocalDateTime recebidoEm,
        LocalDateTime processadoEm) {
}
