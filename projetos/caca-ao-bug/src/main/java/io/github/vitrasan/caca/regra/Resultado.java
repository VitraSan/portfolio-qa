package io.github.vitrasan.caca.regra;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resposta do sistema: o cálculo ou o motivo da recusa, nunca os dois. */
public record Resultado(Integer turno, LocalDate diaDeProducao, Integer minutos, BigDecimal refugoPorCento, Situacao situacao,
                        Integer pecasEsperadas, String recusa) {

    public enum Situacao { OK, ATENCAO, PARAR }

    static Resultado recusado(String motivo) {
        return new Resultado(null, null, null, null, null, null, motivo);
    }
}
