package io.github.vitrasan.quimicos.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Lote(long id, long produtoId, String lote, LocalDate validade, BigDecimal saldo, String local) {

    public SituacaoValidade situacao(LocalDate hoje) {
        return SituacaoValidade.de(validade, hoje);
    }

    /** Pode sair do almoxarifado hoje: está lá, tem saldo e não venceu. */
    public boolean disponivel(LocalDate hoje) {
        return Local.ALMOXARIFADO.equals(local) && saldo.signum() > 0 && situacao(hoje) != SituacaoValidade.VENCIDO;
    }
}
