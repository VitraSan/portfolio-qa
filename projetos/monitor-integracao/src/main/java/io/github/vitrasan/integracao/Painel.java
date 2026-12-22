package io.github.vitrasan.integracao;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.vitrasan.integracao.dominio.StatusIntegracao;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** @param ultimaIntegracao nula enquanto nada foi integrado */
public record Painel(Map<StatusIntegracao, Long> totais, List<ErrosPorMotivo> errosPorMotivo, Ultima ultimaIntegracao) {

    public record ErrosPorMotivo(String motivo, long quantidade) { }

    public record Ultima(String vin, String modelo, LocalDate data, @JsonFormat(pattern = "HH:mm") LocalTime hora) { }
}
