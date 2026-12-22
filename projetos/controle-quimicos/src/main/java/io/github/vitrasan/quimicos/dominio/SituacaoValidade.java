package io.github.vitrasan.quimicos.dominio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public enum SituacaoValidade {
    /** Validade anterior a hoje. Vencer hoje ainda pode ser usado. */
    VENCIDO,
    /** Vence em até {@value #DIAS_ALERTA} dias. */
    A_VENCER,
    OK;

    static final int DIAS_ALERTA = 30;

    public static SituacaoValidade de(LocalDate validade, LocalDate hoje) {
        long dias = ChronoUnit.DAYS.between(hoje, validade);
        if (dias < 0) {
            return VENCIDO;
        }
        return dias <= DIAS_ALERTA ? A_VENCER : OK;
    }
}
