package io.github.vitrasan.etiquetas.dominio;

import java.time.Instant;
import java.util.Map;

/** @param ultimoReset nulo enquanto não houver nenhuma contagem */
public record Estoque(
        int saldoInicial,
        int consumido,
        int saldo,
        int minimo,
        boolean alerta,
        int veiculosRestantes,
        Map<Fabricante, Integer> consumoPorFabricante,
        Contagem ultimoReset) {

    public record Contagem(Instant data, String usuario) { }

    /** Etiquetas para 10 veículos. */
    static final int MINIMO = 10 * Etiqueta.POR_VEICULO;

    static Estoque calcular(int saldoInicial, Map<Fabricante, Integer> consumo, Contagem ultima) {
        int consumido = consumo.values().stream().mapToInt(Integer::intValue).sum();
        int saldo = saldoInicial - consumido;
        return new Estoque(saldoInicial, consumido, saldo, MINIMO, saldo < MINIMO, saldo / Etiqueta.POR_VEICULO, consumo, ultima);
    }
}
