package io.github.vitrasan.quimicos.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * FEFO (First Expired, First Out): de quais lotes retirar a quantidade, começando pelo que vence primeiro.
 *
 * @param faltante quanto falta quando o saldo válido não cobre o pedido; zero se cobre
 */
public record SugestaoFefo(BigDecimal faltante, List<Retirada> retiradas) {

    public record Retirada(String lote, BigDecimal quantidade, LocalDate validade) { }

    private static final Comparator<Lote> VENCE_PRIMEIRO = Comparator.comparing(Lote::validade).thenComparing(Lote::lote);

    public boolean suficiente() {
        return faltante.signum() == 0;
    }

    public static SugestaoFefo calcular(List<Lote> lotes, BigDecimal quantidade, LocalDate hoje) {
        if (quantidade.signum() <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser maior que zero");
        }
        List<Retirada> retiradas = new ArrayList<>();
        BigDecimal restante = quantidade;
        for (Lote lote : lotes.stream().filter(l -> l.disponivel(hoje)).sorted(VENCE_PRIMEIRO).toList()) {
            if (restante.signum() == 0) {
                break;
            }
            BigDecimal retirar = lote.saldo().min(restante);
            retiradas.add(new Retirada(lote.lote(), retirar, lote.validade()));
            restante = restante.subtract(retirar);
        }
        return new SugestaoFefo(restante, List.copyOf(retiradas));
    }
}
